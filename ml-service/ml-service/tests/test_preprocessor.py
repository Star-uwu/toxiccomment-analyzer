import unittest

from app.errors import EmptyTextError
from app.preprocessor import preprocess


class PreprocessorTest(unittest.TestCase):
    def test_keeps_case_punctuation_and_cyrillic(self):
        self.assertEqual(preprocess("  YOU are STUPID!!!  "), "YOU are STUPID!!!")
        self.assertEqual(preprocess("Ты — идиот!"), "Ты — идиот!")

    def test_strips_html_from_youtube(self):
        self.assertEqual(preprocess('Супер<br>видео <a href="x">ссылка</a>'), "Супер видео ссылка")

    def test_removes_urls_and_zero_width(self):
        self.assertEqual(preprocess("смотри https://example.com/a?b=1 тут\u200b"), "смотри тут")

    def test_collapses_whitespace(self):
        self.assertEqual(preprocess("a \n\n  b\t c"), "a b c")

    def test_empty_raises(self):
        for bad in ["", "   ", "\n\t", "<br>", "https://example.com", None]:
            with self.assertRaises(EmptyTextError, msg=repr(bad)):
                preprocess(bad)

    def test_truncates(self):
        self.assertEqual(len(preprocess("a" * 10, max_chars=4)), 4)


if __name__ == "__main__":
    unittest.main()
