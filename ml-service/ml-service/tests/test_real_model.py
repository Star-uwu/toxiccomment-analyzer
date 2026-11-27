"""РЕАЛЬНЫЕ предсказания модели. Запуск: RUN_MODEL_TESTS=1 pytest tests/test_real_model.py -v
(нужны torch, transformers и доступ к Hugging Face при первом запуске)."""
import json
import os
from pathlib import Path

import pytest

pytestmark = pytest.mark.skipif(os.getenv("RUN_MODEL_TESTS") != "1", reason="RUN_MODEL_TESTS=1 не задан")

SAMPLES = json.loads((Path(__file__).parent.parent / "data" / "samples.json").read_text(encoding="utf-8"))


@pytest.fixture(scope="module")
def clf():
    from app.classifier import ToxicityClassifier
    from app.model_loader import ModelLoader
    return ToxicityClassifier(ModelLoader())


@pytest.mark.parametrize("lang", ["en", "ru"])
def test_accuracy_per_language(clf, lang):
    items = [s for s in SAMPLES if s["lang"] == lang]
    results = clf.predict_batch([s["text"] for s in items])
    correct = sum(r.is_toxic == s["toxic"] for s, r in zip(items, results))
    assert correct / len(items) >= 0.8, f"{lang}: {correct}/{len(items)}"


def test_obvious_cases_en(clf):
    assert clf.predict("You are absolutely stupid!").is_toxic is True
    assert clf.predict("Great video, thanks for sharing!").is_toxic is False


def test_obvious_cases_ru(clf):
    assert clf.predict("Ты полный идиот, заткнись!").is_toxic is True
    assert clf.predict("Спасибо за видео, очень полезно!").is_toxic is False


def test_scores_differ_between_inputs(clf):
    a, b = clf.predict_batch(["You are absolutely stupid!", "Have a nice day"])
    assert a.score > 0.5 > b.score and a.score != b.score
