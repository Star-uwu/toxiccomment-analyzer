# ML-сервис

FastAPI + Hugging Face Transformers. Модель задаётся `MODEL_NAME` (по умолчанию `unitary/multilingual-toxic-xlm-roberta`).

Модули: `model_loader.py` (загрузка), `preprocessor.py` (очистка текста), `classifier.py` (инференс), `schemas.py` (ответы), `labels.py` (сопоставление меток), `main.py` (HTTP).

## Запуск и проверка (локально)
```bash
python -m venv .venv && source .venv/bin/activate      # Windows: .venv\Scripts\activate
pip install -r requirements-dev.txt
uvicorn app.main:app --port 8000                       # первый старт скачивает модель
curl -X POST localhost:8000/predict -H "Content-Type: application/json" -d '{"text":"You are absolutely stupid!"}'

pytest                                                 # быстрые тесты (модель не нужна)
python scripts/check_predictions.py                    # реальные предсказания на 24 примерах RU/EN -> data/prediction_report.md
RUN_MODEL_TESTS=1 pytest tests/test_real_model.py -v   # то же как pytest
```
Заявлять в README/интерфейсе поддержку языка можно только если `check_predictions.py` показал ≥ 80% для него.
