"""Проверка РЕАЛЬНЫХ предсказаний модели на data/samples.json.

Запуск (из каталога ml-service, нужны torch и transformers, при первом запуске скачивается модель):
    python scripts/check_predictions.py
Результат: таблица в консоли + data/prediction_report.md. Код выхода 1, если точность < 0.8
хотя бы для одного языка. По этому отчёту решается, какие языки можно заявлять в README.
"""
import json
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from app.classifier import ToxicityClassifier  # noqa: E402
from app.model_loader import ModelLoader  # noqa: E402

MIN_ACCURACY = 0.8


def run() -> int:
    samples = json.loads((ROOT / "data" / "samples.json").read_text(encoding="utf-8"))
    loader = ModelLoader()
    clf = ToxicityClassifier(loader)
    results = clf.predict_batch([s["text"] for s in samples])

    rows, per_lang = [], defaultdict(lambda: [0, 0])
    cat_checked = cat_ok = 0
    for s, r in zip(samples, results):
        ok = r.is_toxic == s["toxic"]
        per_lang[s["lang"]][0] += ok
        per_lang[s["lang"]][1] += 1
        top = next((c for c in r.categories if c.key != "toxicity"), None)
        cat_note = ""
        if s.get("category"):
            cat_checked += 1
            hit = any(c.key == s["category"] and c.detected for c in r.categories)
            cat_ok += hit
            cat_note = f"ожидалась {s['category']}: {'да' if hit else 'нет'}"
        rows.append((s["lang"], s["text"], s["toxic"], r.is_toxic, r.score,
                     f"{top.key} {top.score:.2f}" if top else "-", cat_note, ok))

    lines = [f"# Отчёт о предсказаниях модели `{loader.model_name}`", "",
             f"Устройство: {loader.device}. Метки: {', '.join(loader.labels)}", "",
             "| Язык | Текст | Ожидалось | Получено | P(toxic) | Топ-категория | Категория | OK |",
             "|---|---|---|---|---|---|---|---|"]
    for lang, text, exp, got, score, top, note, ok in rows:
        lines.append(f"| {lang} | {text} | {'Toxic' if exp else 'Safe'} | {'Toxic' if got else 'Safe'} "
                     f"| {score:.2f} | {top} | {note} | {'✅' if ok else '❌'} |")
    lines += ["", "## Точность по языкам"]
    failed = False
    for lang, (good, total) in sorted(per_lang.items()):
        acc = good / total
        failed |= acc < MIN_ACCURACY
        lines.append(f"- {lang}: {good}/{total} = {acc:.0%}" + ("  (НИЖЕ ПОРОГА)" if acc < MIN_ACCURACY else ""))
    if cat_checked:
        lines.append(f"- Ожидаемая категория обнаружена: {cat_ok}/{cat_checked}")

    report = "\n".join(lines)
    (ROOT / "data" / "prediction_report.md").write_text(report, encoding="utf-8")
    print(report)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(run())
