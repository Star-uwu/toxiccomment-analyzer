"""Model Loader: ленивая загрузка предобученной модели из Hugging Face."""
import logging
import threading
from typing import List, Optional

from . import config
from .errors import ModelUnavailableError
from .labels import resolve_labels

log = logging.getLogger("ml.loader")


class ModelLoader:
    def __init__(self, model_name: str = config.MODEL_NAME):
        self.model_name = model_name
        self.tokenizer = None
        self.model = None
        self.labels: List[str] = []
        self.device: Optional[str] = None
        self.last_error: Optional[str] = None
        self._lock = threading.Lock()

    @property
    def loaded(self) -> bool:
        return self.model is not None

    def load(self) -> None:
        """Загружает модель. Бросает ModelUnavailableError, если не удалось."""
        if self.loaded:
            return
        with self._lock:
            if self.loaded:
                return
            try:
                import torch  # импорт здесь, чтобы модуль импортировался без torch (тесты)
                from transformers import AutoModelForSequenceClassification, AutoTokenizer

                log.info("Загрузка модели %s ...", self.model_name)
                tokenizer = AutoTokenizer.from_pretrained(self.model_name)
                model = AutoModelForSequenceClassification.from_pretrained(self.model_name)
                model.eval()
                device = "cuda" if torch.cuda.is_available() else "cpu"
                model.to(device)
                labels = resolve_labels(model.config.id2label, model.config.num_labels, config.FALLBACK_LABELS)
            except ModelUnavailableError as e:
                self.last_error = str(e)
                log.error("Модель непригодна: %s", e)
                raise
            except Exception as e:  # сеть, диск, неверное имя модели и т.д.
                self.last_error = f"{type(e).__name__}: {e}"
                log.error("Не удалось загрузить модель: %s", self.last_error)
                raise ModelUnavailableError(f"Модель {self.model_name} недоступна: {self.last_error}") from e
            self.tokenizer, self.model, self.labels, self.device = tokenizer, model, labels, device
            self.last_error = None
            log.info("Модель загружена: device=%s labels=%s", device, labels)
