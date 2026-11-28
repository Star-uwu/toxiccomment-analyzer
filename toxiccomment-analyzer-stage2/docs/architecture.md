# ToxicComment Analyzer — архитектура

Учебный проект. Принцип: минимум компонентов, всё реально работает, ничего не имитируется.

## 1. Компоненты

```mermaid
flowchart LR
    UI[React + Vite + TS] --> API[Spring Boot API]
    API --> DB[(PostgreSQL)]
    API --> ML[FastAPI ML-сервис]
    API --> YT[YouTube Data API v3]
```

Frontend общается только с backend. ML-сервис и БД наружу не публикуются.

## 2. Структура репозитория

```
toxiccomment-analyzer/
├── backend/      controller, service, repository, entity, dto, mapper, exception, config, integration, specification
├── ml-service/   app/{model_loader,preprocessor,classifier,schemas,labels,main}.py, tests/, scripts/, data/
├── frontend/     src/{pages,components,api,lib}
├── docs/
├── docker-compose.yml  .env.example  .gitignore  README.md
```

## 3. Модель и честные ограничения

| Тема | Решение |
|---|---|
| Модель | `unitary/multilingual-toxic-xlm-roberta` (Hugging Face), только инференс. Имя в `MODEL_NAME`. |
| Выходы модели | **Одна метка `toxic`** → одна общая оценка токсичности (0..1). Многокатегорийной классификации нет. |
| Категории (Insult, Threat и т.д.) | **Не реализованы**, пока нет подходящей модели. Структура БД и API готова: категории появятся автоматически, если ML-сервис начнёт возвращать `categories[].detected = true` для меток, отличных от `toxicity`. Ничего не выдумывается. |
| Порог | `is_toxic = score >= TOXICITY_THRESHOLD` (по умолчанию 0.5), считается в ML-сервисе. |
| Языки | RU/EN заявляются на основании `ml-service/data/prediction_report.md` (скрипт `check_predictions.py`). |
| Объяснение результата | Строится backend'ом только из реальной оценки модели (и категорий, если они вернулись). |
| ML недоступен | `503 ML_SERVICE_UNAVAILABLE`, в БД ничего не пишется, результат не подделывается. |
| YouTube без ключа | `503 YOUTUBE_API_KEY_MISSING`. Ручной анализ и Demo работают. |
| Demo | Подготовленные тексты (`demo-comments.json`) идут через настоящую ML-модель, сохраняются как `source=DEMO` без видео и везде помечаются «Demo». |
| Дубликаты | Комментарий уникален по `(source, external_id)`; повторный импорт обновляет записи. |
| Пустая БД | Статистика возвращает нули и пустые массивы; фальшивых данных нет. |
| Авторизация | Нет (первая версия). |

## 4. ER-диаграмма

```mermaid
erDiagram
    VIDEOS ||--o{ COMMENTS : has
    COMMENTS ||--|| ANALYSIS_RESULTS : has
    ANALYSIS_RESULTS ||--o{ ANALYSIS_CATEGORY_SCORES : has
    TOXICITY_CATEGORIES ||--o{ ANALYSIS_CATEGORY_SCORES : used_in

    VIDEOS {
        bigint id PK
        varchar youtube_video_id UK
        varchar title
        varchar channel_title
        varchar url
        timestamptz analyzed_at
    }
    COMMENTS {
        bigint id PK
        varchar external_id "UK вместе с source"
        varchar content
        varchar author_name
        timestamptz published_at
        varchar source "TEXT | YOUTUBE | DEMO"
        bigint video_id FK "nullable"
        timestamptz created_at
    }
    ANALYSIS_RESULTS {
        bigint id PK
        bigint comment_id FK, UK
        boolean is_toxic
        double score
        double confidence
        varchar model_name
        timestamptz analyzed_at
    }
    TOXICITY_CATEGORIES {
        bigint id PK
        varchar category_code UK
        varchar name
        varchar description
    }
    ANALYSIS_CATEGORY_SCORES {
        bigint id PK
        bigint analysis_result_id FK
        bigint category_id FK
        double score
    }
```

Таблицы категорий сейчас пусты (см. раздел 3). Миграция: `backend/src/main/resources/db/migration/V1__init.sql`.

## 5. REST API (backend)

| Endpoint | Назначение | Ошибки |
|---|---|---|
| `POST /api/analyze/text` | `{text}` ≤ 5000 символов → результат + сохранение | 400, 503 |
| `POST /api/youtube/analyze` | `{url, maxComments?}` (по умолчанию 200, максимум 1000) | 400, 403 `COMMENTS_DISABLED`, 404 `VIDEO_NOT_FOUND`, 429 `YOUTUBE_QUOTA_EXCEEDED`, 502, 503 |
| `POST /api/youtube/demo` | Demo через настоящий ML | 503 |
| `GET /api/youtube/videos`, `/{id}` | видео со статистикой | 404 |
| `GET /api/comments` | `q, toxic, source, videoId, category, sortBy, direction, page, size` | 400 |
| `GET /api/comments/{id}` | подробный результат | 404 |
| `GET /api/dashboard/statistics` | `from, to` (yyyy-MM-dd) | 400 |
| `GET /api/reports` | `from, to, format=json\|csv` | 400 |
| `GET /api/health` | backend, БД, ML, наличие YouTube-ключа, несекретная конфигурация | 503 только если БД недоступна |

Формат ошибки: `{timestamp, status, code, message, path, details[]}` (`@RestControllerAdvice`).
Swagger UI: `/swagger-ui.html`.

ML-сервис: `POST /predict`, `POST /predict/batch` (≤ 64 текстов), `GET /health`.

## 6. Известные ограничения

- Импорт YouTube синхронный: запрос возвращается после анализа всех комментариев. На CPU это может занять минуты при 1000 комментариев; прогресс в UI — индикатор ожидания, не процент.
- Загружаются только комментарии верхнего уровня (без ответов). Каждая страница из 100 комментариев стоит 1 единицу квоты YouTube (лимит по умолчанию — 10 000 в сутки).
- Поиск по тексту использует `lower()` СУБД; для кириллицы нужна UTF-8-локаль (в образе `postgres:16-alpine` по умолчанию работает корректно для типичных случаев, но не гарантируется для всех регистров).
- Динамика строится по дате анализа (UTC), а не по дате публикации комментария.
