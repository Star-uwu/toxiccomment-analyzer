"""Формат и логика ответа (без модели): логиты -> PredictResponse."""
import pytest

from app.classifier import build_response, sigmoid
from app.errors import InvalidInputError

LABELS = ["toxicity", "insult", "threat", "identity_attack"]


def test_toxic_response_shape_and_math():
    r = build_response([3.0, 2.5, -4.0, -5.0], LABELS, "m")
    assert r.is_toxic is True
    assert r.score == pytest.approx(sigmoid(3.0), abs=1e-4)
    assert r.confidence == r.score
    assert [c.key for c in r.categories][:2] == ["toxicity", "insult"]  # отсортированы по убыванию
    assert {c.key for c in r.categories if c.detected} == {"toxicity", "insult"}
    assert all(0 <= c.score <= 1 for c in r.categories)


def test_non_toxic_confidence_is_inverse_probability():
    r = build_response([-3.0, -4.0, -5.0, -5.0], LABELS, "m")
    assert r.is_toxic is False
    assert r.confidence == pytest.approx(1 - sigmoid(-3.0), abs=1e-4)
    assert not any(c.detected for c in r.categories)


def test_threshold_is_respected():
    logits = [0.4, -1, -1, -1]  # sigmoid(0.4) ~ 0.599
    assert build_response(logits, LABELS, "m", toxicity_threshold=0.5).is_toxic is True
    assert build_response(logits, LABELS, "m", toxicity_threshold=0.7).is_toxic is False


def test_mismatched_lengths_rejected():
    with pytest.raises(InvalidInputError):
        build_response([1.0, 2.0], LABELS, "m")


def test_sigmoid_is_stable_for_extreme_values():
    assert sigmoid(-1000) == 0.0
    assert sigmoid(1000) == 1.0
