# API Reference

Все запросы Frontend идут через Nginx-прокси `/api` к Spring Boot. JSON-запросы используют `Content-Type: application/json`.

| Метод | Endpoint | Назначение |
|---|---|---|
| GET | `/api/health` | Health Backend, PostgreSQL, ML, YouTube |
| POST | `/api/analyze/text` | Анализ текста, body: `{"text":"..."}` |
| GET | `/api/comments` | Поиск и фильтры комментариев |
| GET | `/api/comments/{id}` | Один комментарий |
| GET | `/api/dashboard/statistics` | Статистика, опционально `from`, `to` (yyyy-MM-dd) |
| POST | `/api/youtube/analyze` | Анализ видео, body: `{"url":"...","maxComments":200}` |
| POST | `/api/youtube/demo` | Демо через настоящую ML-модель |
| GET | `/api/youtube/videos` | Страница видео |
| GET | `/api/youtube/videos/{id}` | Видео по ID |
| GET | `/api/reports?format=json` | JSON-отчёт |
| GET | `/api/reports?format=csv` | CSV-экспорт |

## GET /api/comments параметры

- `q` — поиск по тексту
- `toxic` — `true` / `false`
- `source` — источник (например, TEXT / YOUTUBE)
- `videoId` — ID видео
- `category` — категория
- `sortBy` — `analyzedAt`, `score`, `published`
- `direction` — `asc` / `desc`
- `page` — индекс страницы с нуля
- `size` — размер страницы (до 100)

Ошибки API возвращаются с HTTP status и JSON-описанием. Вызовы YouTube могут завершиться ошибками неверной ссылки, отключённых комментариев, отсутствующего видео, исчерпанной квоты или отсутствующего ключа. Схемы DTO и интерактивная документация доступны в Swagger UI.
