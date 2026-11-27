"""Сопоставление меток модели с категориями проекта (без torch)."""
from typing import Dict, List

from .errors import ModelUnavailableError

_ALIASES = {
    "toxic": "toxicity",
    "severe_toxic": "severe_toxicity",
    "identity_hate": "identity_attack",
    "sexual": "sexual_explicit",
}

# Отображаемые названия. "Hate Speech" из ТЗ покрывается Identity Attack:
# отдельной метки Hate Speech у модели нет.
DISPLAY = {
    "toxicity": ("Toxicity", "Общая токсичность"),
    "severe_toxicity": ("Severe Toxicity", "Сильная токсичность"),
    "obscene": ("Obscene", "Нецензурная лексика"),
    "identity_attack": ("Identity Attack", "Атака на личность/группу (включая Hate Speech)"),
    "insult": ("Insult", "Оскорбление"),
    "threat": ("Threat", "Угроза"),
    "sexual_explicit": ("Sexual Explicit", "Сексуально откровенный контент"),
}


def normalize(name: str) -> str:
    key = name.strip().lower().replace("-", "_").replace(" ", "_")
    return _ALIASES.get(key, key)


def resolve_labels(id2label: Dict, num_labels: int, fallback: List[str]) -> List[str]:
    """Возвращает список имён меток в порядке выходов модели.

    Если в конфиге модели осмысленные имена - используем их. Если там LABEL_N -
    используем fallback, но только при совпадении длины. Угадывать порядок нельзя:
    неверное сопоставление дало бы ложные категории.
    """
    names = [str(id2label.get(i, id2label.get(str(i), f"LABEL_{i}"))) for i in range(num_labels)]
    generic = all(n.upper().startswith("LABEL_") for n in names)
    if not generic:
        labels = [normalize(n) for n in names]
    else:
        if len(fallback) != num_labels:
            raise ModelUnavailableError(
                f"В модели {num_labels} выходов без имён, а FALLBACK_LABELS содержит {len(fallback)}. "
                "Задайте FALLBACK_LABELS в соответствии с карточкой модели."
            )
        labels = [normalize(n) for n in fallback]
    if "toxicity" not in labels:
        raise ModelUnavailableError(f"В модели нет метки toxicity, найдены: {labels}")
    return labels
