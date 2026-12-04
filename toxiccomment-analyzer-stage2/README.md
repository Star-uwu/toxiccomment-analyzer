# ToxicComment Analyzer

Система анализа токсичности комментариев: React-интерфейс, Spring Boot API, PostgreSQL и FastAPI ML-сервис с мультиязычной моделью XLM-R.

## Архитектура

- **Frontend** — React 18 + TypeScript + Vite + Recharts, раздаётся Nginx.
- **Backend** — Spring Boot 3.3.5 / Java 21, REST API.
- **Database** — PostgreSQL 16, миграции Flyway.
- **ML Service** — FastAPI, `unitary/multilingual-toxic-xlm-roberta`.
- **YouTube** — YouTube Data API v3 для публичных комментариев.

## Запуск через Docker Compose

1. Перейдите в `toxiccomment-analyzer-stage2`.
2. Создайте локальный `.env` (не коммитьте его):

```env
POSTGRES_DB=toxiccomment
POSTGRES_USER=toxic
POSTGRES_PASSWORD=change_me_to_a_strong_password
BACKEND_PORT=8080
YOUTUBE_API_KEY=
```

3. Соберите и запустите сервисы:

```bash
docker compose up --build -d
```

4. Откройте Frontend через порт **3000** (в Codespaces — откройте forwarded port 3000). API доступен через Nginx по `/api`; прямой backend — `http://localhost:8080`.

Проверка:

- `http://localhost:3000/health` — Nginx health.
- `http://localhost:3000/api/health` — состояние Backend, БД, ML и YouTube.
- `http://localhost:8080/swagger-ui/index.html` — Swagger UI.

## Разработка Frontend отдельно

```bash
cd frontend
npm install
npm run dev
```

Для Vite dev server настройте proxy `/api` на `http://localhost:8080` либо используйте Docker Compose.

## YouTube API

1. Создайте проект в [Google Cloud Console](https://console.cloud.google.com/).
2. Включите **YouTube Data API v3** в API Library.
3. Создайте API key в Credentials и ограничьте его YouTube Data API v3.
4. Укажите ключ в `.env` как `YOUTUBE_API_KEY=...`.
5. Пересоздайте Backend: `docker compose up -d --force-recreate backend`.
6. Проверьте `/api/health`: поле `youtube.configured` должно быть `true`.

Для чтения публичных комментариев обычно достаточно API key. Для приватных пользовательских данных требуется OAuth 2.0. Ключ не помещайте во Frontend, Git или публичные логи. Учитывайте дневную квоту YouTube API; стоимость методов зависит от операции. Если владелец видео отключил комментарии, загрузить их нельзя.

## Основные страницы

1. Обзор — статистика из `GET /api/dashboard/statistics`.
2. Анализ текста — `POST /api/analyze/text`.
3. Комментарии — `GET /api/comments` с фильтрами и пагинацией.
4. YouTube — `POST /api/youtube/analyze`, демо `POST /api/youtube/demo`.
5. Отчёты — `GET /api/reports?format=json|csv`.
6. Состояние системы — `GET /api/health`.

Подробности API: [docs/api.md](docs/api.md).
