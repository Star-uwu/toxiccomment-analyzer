"""Text Preprocessor: лёгкая очистка текста комментария перед моделью.

Регистр, пунктуацию и эмодзи НЕ трогаем: для токсичности они несут сигнал
("YOU ARE STUPID!!!"), а модель обучалась на сырых комментариях.
"""
import re
import unicodedata

from .errors import EmptyTextError

_HTML_TAG = re.compile(r"<[^>]+>")
_URL = re.compile(r"https?://\S+|www\.\S+", re.IGNORECASE)
_ZERO_WIDTH = re.compile(r"[\u200b\u200c\u200d\u2060\ufeff]")
_SPACES = re.compile(r"\s+")


def preprocess(text: str, max_chars: int = 5000) -> str:
    """Возвращает очищенный текст или бросает EmptyTextError."""
    if text is None:
        raise EmptyTextError("Текст не передан")
    cleaned = unicodedata.normalize("NFKC", str(text))
    cleaned = _ZERO_WIDTH.sub("", cleaned)
    cleaned = _HTML_TAG.sub(" ", cleaned)  # YouTube отдаёт textDisplay с HTML (<br>, <a>)
    cleaned = _URL.sub(" ", cleaned)
    cleaned = _SPACES.sub(" ", cleaned).strip()
    if not cleaned:
        raise EmptyTextError("Текст пуст после очистки")
    return cleaned[:max_chars]
