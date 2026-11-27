# ToxicComment Analyzer — архитектура

Учебный проект. Принцип: минимум компонентов, всё реально работает.

## 1. Компоненты

```mermaid
flowchart LR
    UI[React + Vite + TS] --> API[Spring Boot API]
    API --> DB[(PostgreSQL)]
    API --> ML[FastAPI ML-сервис]
    API --> YT[YouTube Data API v3]
```

Фронтенд общается только с Spring Boot. ML-сервис и YouTube API наружу не открыты.

## 2. Структура репозитория

```
toxiccomment-analyzer/
├── backend/      controller, service, repository, entity, dto, mapper, exception, config, integration
├── ml-service/   app/{model_loader,preprocessor,classifier,schemas,main}.py, tests/
├── frontend/     src/{pages,components,api,lib}
├── docs/         architecture.md (этот файл)
├── docker-compose.yml  .env.example  .gitignore  README.md
```

## 3. Решения и упрощения

| Тема | Решение |
|---|---|
| Модель | Одна мультиязычная модель Hugging Face, имя задаётся переменной `MODEL_NAME` (по умолчанию `unitary/multilingual-toxic-xlm-roberta`). Не обучаем, только инференс. |
| Языки | RU и EN заявляются только после проверки на тестовых фразах (ml-service/tests). Если модель плохо работает на русском, это пишется в README. |
| Категории | Берутся из меток модели (Jigsaw): Toxicity, Severe Toxicity, Insult, Threat, Obscene, Identity Attack. «Hate Speech» из ТЗ покрывается меткой Identity Attack (отдельной метки у модели нет), это указывается в документации. |
| Порог | `is_toxic = score(toxic) >= 0.5`, порог настраивается `TOXICITY_THRESHOLD`. |
| Объяснение | Текст формируется из реальных оценок категорий («сильнее всего: insult 94%»). |
| Авторизация | Не реализуется. |
| Миграции | Flyway, один файл `V1__init.sql`. |
| YouTube без ключа | Ручной анализ работает полностью. YouTube-страница показывает баннер, API отвечает `503 YOUTUBE_API_KEY_MISSING`. Кнопка «Demo» прогоняет через настоящую модель встроенные примеры и помечает их `source=DEMO`. |
| Если ML недоступен | `503 ML_SERVICE_UNAVAILABLE`, результаты не подделываются. |
| Лимиты YouTube | `maxComments` по умолчанию 300, максимум 1000, 100 комментариев на страницу. Ошибки `quotaExceeded`, `commentsDisabled`, `videoNotFound` обрабатываются отдельно. |
| Повторный анализ | Комментарии уникальны по `(source, external_id)` и обновляются, а не дублируются. |

## 4. ER-диаграмма

```mermaid
erDiagram
    VIDEO ||--o{ COMMENT : has
    COMMENT ||--o| ANALYSIS_RESULT : has
    ANALYSIS_RESULT ||--o{ ANALYSIS_RESULT_CATEGORY : has
    TOXICITY_CATEGORY ||--o{ ANALYSIS_RESULT_CATEGORY : used_in

    VIDEO {
        bigint id PK
        varchar youtube_video_id UK
        varchar title
        varchar channel_title
        varchar url
        timestamp analyzed_at
    }
    COMMENT {
        bigint id PK
        varchar external_id
        text text
        varchar author_name
        timestamp published_at
        varchar source "TEXT | YOUTUBE | DEMO"
        bigint video_id FK "nullable"
    }
    ANALYSIS_RESULT {
        bigint id PK
        bigint comment_id FK, UK
        boolean is_toxic
        double confidence
        varchar model_name
        timestamp analyzed_at
    }
    TOXICITY_CATEGORY {
        bigint id PK
        varchar name UK
        varchar description
    }
    ANALYSIS_RESULT_CATEGORY {
        bigint analysis_result_id FK
        bigint category_id FK
        double score
    }
```

## 5. REST API

| Endpoint | Назначение |
|---|---|
| `POST /api/analyze/text` | `{text}` (1–5000 символов) → результат анализа |
| `POST /api/youtube/analyze` | `{url, maxComments?}` → загрузка, анализ, сохранение |
| `POST /api/youtube/demo` | прогон встроенных примеров через модель |
| `GET /api/youtube/videos`, `/{id}` | список и детали видео со статистикой |
| `GET /api/comments` | `q, toxic, category, source, videoId, sort, page, size` |
| `GET /api/comments/{id}` | подробный результат |
| `GET /api/dashboard/statistics` | `from, to` |
| `GET /api/reports` | сводка, динамика, сравнение видео; `?format=csv` — экспорт |
| `GET /api/health` | backend, БД, ML, наличие YouTube-ключа |

Формат ошибки: `{timestamp, status, code, message, path}` через `@RestControllerAdvice`.

ML-сервис: `POST /predict`, `POST /predict/batch`, `GET /health`.

## 6. Порядок реализации

1. Backend: сущности, миграция, DTO, сервисы, контроллеры, Swagger
2. ML-сервис (рабочая проверка текста) и тесты
3. Интеграция backend ↔ ML, `POST /api/analyze/text` сквозным путём
4. YouTube-интеграция и сохранение в PostgreSQL
5. Frontend: Text Analyzer → YouTube → Dashboard → Comments → Reports
6. Тесты (5+ backend, 3+ ML), Dockerfile'ы, docker-compose, README

Сначала делаем сквозной минимум (текст → ML → БД → UI), потом наращиваем.
