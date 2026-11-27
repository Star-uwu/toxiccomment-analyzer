"""HTTP-слой: формат ответов и обработка ошибок (классификатор подменён, модель не нужна)."""
import pytest
from fastapi.testclient import TestClient

from app.classifier import build_response
from app.errors import ModelUnavailableError
from app.main import app, get_classifier

LABELS = ["toxicity", "insult", "threat"]


class FakeClassifier:
    """Детерминированная подмена: логика 'есть слово idiot' только для проверки HTTP-слоя."""

    def predict_batch(self, texts):
        return [build_response([4.0, 3.0, -4.0] if "idiot" in t else [-4.0, -4.0, -4.0], LABELS, "fake")
                for t in texts]

    def predict(self, text):
        return self.predict_batch([text])[0]


class BrokenClassifier:
    def predict(self, text):
        raise ModelUnavailableError("Модель недоступна: test")

    predict_batch = predict


@pytest.fixture()
def client():
    app.dependency_overrides[get_classifier] = lambda: FakeClassifier()
    with TestClient(app, raise_server_exceptions=False) as c:
        yield c
    app.dependency_overrides.clear()


def test_predict_response_format(client):
    r = client.post("/predict", json={"text": "you idiot"})
    assert r.status_code == 200
    body = r.json()
    assert set(body) == {"is_toxic", "score", "confidence", "categories", "model_name"}
    assert body["is_toxic"] is True
    assert {"key", "name", "description", "score", "detected"} <= set(body["categories"][0])


def test_batch_keeps_order(client):
    r = client.post("/predict/batch", json={"texts": ["hello", "you idiot", "bye"]})
    assert r.status_code == 200
    assert [x["is_toxic"] for x in r.json()["results"]] == [False, True, False]


def test_empty_text_is_rejected(client):
    assert client.post("/predict", json={"text": ""}).status_code == 422
    assert client.post("/predict", json={}).status_code == 422
    assert client.post("/predict/batch", json={"texts": []}).status_code == 422


def test_too_long_text_is_rejected(client):
    assert client.post("/predict", json={"text": "a" * 5001}).status_code == 422


def test_model_error_returns_503_not_fake_result():
    app.dependency_overrides[get_classifier] = lambda: BrokenClassifier()
    try:
        with TestClient(app) as c:
            r = c.post("/predict", json={"text": "hello"})
            assert r.status_code == 503
            assert r.json()["code"] == "MODEL_UNAVAILABLE"
    finally:
        app.dependency_overrides.clear()


def test_health_reports_unavailable_model(monkeypatch):
    from app import main
    monkeypatch.setattr(main.loader, "load", lambda: (_ for _ in ()).throw(ModelUnavailableError("x")))
    with TestClient(app) as c:
        body = c.get("/health").json()
        assert body["model_loaded"] is False and body["status"] == "unavailable"
