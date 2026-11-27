import unittest

from app.errors import ModelUnavailableError
from app.labels import normalize, resolve_labels

FALLBACK = ["toxicity", "severe_toxicity", "obscene", "identity_attack", "insult", "threat", "sexual_explicit"]


class LabelsTest(unittest.TestCase):
    def test_named_labels_are_normalized(self):
        id2label = {0: "toxic", 1: "severe_toxic", 2: "obscene", 3: "threat", 4: "insult", 5: "identity_hate"}
        labels = resolve_labels(id2label, 6, FALLBACK)
        self.assertEqual(labels, ["toxicity", "severe_toxicity", "obscene", "threat", "insult", "identity_attack"])

    def test_generic_labels_use_fallback_when_length_matches(self):
        id2label = {i: f"LABEL_{i}" for i in range(7)}
        self.assertEqual(resolve_labels(id2label, 7, FALLBACK), FALLBACK)

    def test_generic_labels_with_wrong_length_fail_instead_of_guessing(self):
        id2label = {i: f"LABEL_{i}" for i in range(6)}
        with self.assertRaises(ModelUnavailableError):
            resolve_labels(id2label, 6, FALLBACK)

    def test_model_without_toxicity_label_is_rejected(self):
        with self.assertRaises(ModelUnavailableError):
            resolve_labels({0: "positive", 1: "negative"}, 2, FALLBACK)

    def test_normalize(self):
        self.assertEqual(normalize(" Identity-Hate "), "identity_attack")


if __name__ == "__main__":
    unittest.main()
