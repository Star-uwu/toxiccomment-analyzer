"""Настройки ML-сервиса. Все значения берутся из переменных окружения."""
import os

MODEL_NAME = os.getenv("MODEL_NAME", "unitary/multilingual-toxic-xlm-roberta")
# Порог для итогового решения Toxic / Non-toxic по метке "toxicity"
TOXICITY_THRESHOLD = float(os.getenv("TOXICITY_THRESHOLD", "0.5"))
# Порог, при котором отдельная категория считается "обнаруженной"
CATEGORY_THRESHOLD = float(os.getenv("CATEGORY_THRESHOLD", "0.5"))
MAX_TOKENS = int(os.getenv("MAX_TOKENS", "256"))
MAX_TEXT_CHARS = int(os.getenv("MAX_TEXT_CHARS", "5000"))
MAX_BATCH_SIZE = int(os.getenv("MAX_BATCH_SIZE", "64"))
INFERENCE_CHUNK = int(os.getenv("INFERENCE_CHUNK", "16"))
# Порядок меток, если в config модели они названы LABEL_0, LABEL_1 ...
# (порядок Detoxify multilingual). Длина обязана совпасть с num_labels модели.
FALLBACK_LABELS = [
    s.strip()
    for s in os.getenv(
        "FALLBACK_LABELS",
        "toxicity,severe_toxicity,obscene,identity_attack,insult,threat,sexual_explicit",
    ).split(",")
    if s.strip()
]
# Языки, которые мы заявляем. Подтверждаются scripts/check_predictions.py
DECLARED_LANGUAGES = [s.strip() for s in os.getenv("DECLARED_LANGUAGES", "en,ru").split(",") if s.strip()]
