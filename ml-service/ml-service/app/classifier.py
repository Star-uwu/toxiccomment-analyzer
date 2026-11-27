"""Toxicity Classifier: инференс + преобразование логитов в ответ."""
import math
from typing import List, Sequence

from . import config
from .errors import InvalidInputError, MlServiceError, ModelUnavailableError
from .labels import DISPLAY
from .model_loader import ModelLoader
from .preprocessor import preprocess
from .schemas import CategoryScore, PredictResponse


def sigmoid(x: float) -> float:
    if x >= 0:
        return 1.0 / (1.0 + math.exp(-x))
    e = math.exp(x)
    return e / (1.0 + e)


def build_response(
    logits: Sequence[float],
    labels: Sequence[str],
    model_name: str,
    toxicity_threshold: float = config.TOXICITY_THRESHOLD,
    category_threshold: float = config.CATEGORY_THRESHOLD,
) -> PredictResponse:
    """Чистая функция: логиты -> PredictResponse. Не зависит от torch."""
    if len(logits) != len(labels):
        raise InvalidInputError("Число выходов модели не совпадает с числом меток")
    scores = {label: sigmoid(float(v)) for label, v in zip(labels, logits)}
    tox = scores["toxicity"]
    is_toxic = tox >= toxicity_threshold

    categories = []
    for key, score in sorted(scores.items(), key=lambda kv: kv[1], reverse=True):
        name, desc = DISPLAY.get(key, (key.replace("_", " ").title(), key))
        categories.append(
            CategoryScore(key=key, name=name, description=desc, score=round(score, 4),
                          detected=score >= category_threshold)
        )
    confidence = tox if is_toxic else 1.0 - tox
    return PredictResponse(
        is_toxic=is_toxic, score=round(tox, 4), confidence=round(max(confidence, 0.5), 4),
        categories=categories, model_name=model_name,
    )


class ToxicityClassifier:
    def __init__(self, loader: ModelLoader):
        self.loader = loader

    def predict(self, text: str) -> PredictResponse:
        return self.predict_batch([text])[0]

    def predict_batch(self, texts: List[str]) -> List[PredictResponse]:
        if not texts:
            raise InvalidInputError("Список текстов пуст")
        if len(texts) > config.MAX_BATCH_SIZE:
            raise InvalidInputError(f"Максимум {config.MAX_BATCH_SIZE} текстов за запрос")
        cleaned = []
        for i, t in enumerate(texts):
            try:
                cleaned.append(preprocess(t, config.MAX_TEXT_CHARS))
            except MlServiceError as e:
                raise type(e)(f"Текст #{i}: {e}") from e

        self.loader.load()  # при ошибке бросит ModelUnavailableError (результат не подделываем)
        import torch

        out: List[PredictResponse] = []
        for start in range(0, len(cleaned), config.INFERENCE_CHUNK):
            chunk = cleaned[start:start + config.INFERENCE_CHUNK]
            try:
                enc = self.loader.tokenizer(chunk, padding=True, truncation=True,
                                            max_length=config.MAX_TOKENS, return_tensors="pt")
                enc = {k: v.to(self.loader.device) for k, v in enc.items()}
                with torch.no_grad():
                    logits = self.loader.model(**enc).logits.cpu().tolist()
            except Exception as e:
                raise ModelUnavailableError(f"Ошибка инференса: {type(e).__name__}: {e}") from e
            for row in logits:
                out.append(build_response(row, self.loader.labels, self.loader.model_name))
        return out
