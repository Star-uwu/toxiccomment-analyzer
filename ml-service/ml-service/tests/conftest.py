import pytest


@pytest.fixture(autouse=True)
def no_model_warmup(monkeypatch):
    """Тесты HTTP-слоя не должны скачивать/загружать модель при старте приложения."""
    from app import main
    monkeypatch.setattr(main.loader, "load", lambda: None)
