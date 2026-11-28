# ER Diagram — ToxicComment Analyzer

## Database schema

The diagram below is based on the Flyway migration
`backend/src/main/resources/db/migration/V1__init.sql` and the JPA entities.

```mermaid
erDiagram
    VIDEOS ||--o{ COMMENTS : contains
    COMMENTS ||--o| ANALYSIS_RESULTS : has
    ANALYSIS_RESULTS ||--o{ ANALYSIS_CATEGORY_SCORES : contains
    TOXICITY_CATEGORIES ||--o{ ANALYSIS_CATEGORY_SCORES : classifies

    VIDEOS {
        BIGINT id PK
        VARCHAR youtube_video_id UK
        VARCHAR title
        VARCHAR channel_title
        VARCHAR url
        TIMESTAMPTZ analyzed_at
    }

    COMMENTS {
        BIGINT id PK
        VARCHAR external_id
        VARCHAR content
        VARCHAR author_name
        TIMESTAMPTZ published_at
        VARCHAR source
        BIGINT video_id FK
        TIMESTAMPTZ created_at
    }

    ANALYSIS_RESULTS {
        BIGINT id PK
        BIGINT comment_id FK,UK
        BOOLEAN is_toxic
        DOUBLE score
        DOUBLE confidence
        VARCHAR model_name
        TIMESTAMPTZ analyzed_at
    }

    TOXICITY_CATEGORIES {
        BIGINT id PK
        VARCHAR category_code UK
        VARCHAR name
        VARCHAR description
    }

    ANALYSIS_CATEGORY_SCORES {
        BIGINT id PK
        BIGINT analysis_result_id FK
        BIGINT category_id FK
        DOUBLE score
    }
```

## Tables and attributes

| Table | Purpose |
|---|---|
| `videos` | YouTube videos whose comments have been imported for analysis. |
| `comments` | Text comments, their source, author and optional link to a video. |
| `analysis_results` | One model analysis result for a comment, including toxicity, score, confidence and model name. |
| `toxicity_categories` | Dictionary of toxicity categories returned by a multi-category model. |
| `analysis_category_scores` | Score assigned to a category within a particular analysis result. |

## Relationships and constraints

1. **videos 1 — N comments.** A comment may reference one video through `comments.video_id`. The column is nullable, so manually submitted text comments do not need a video. Deleting a video cascades to its comments.
2. **comments 1 — 0..1 analysis_results.** `analysis_results.comment_id` is NOT NULL and UNIQUE. Each stored result belongs to exactly one comment; a comment can have at most one stored result. Deleting a comment cascades to its result.
3. **analysis_results 1 — N analysis_category_scores.** Each category score belongs to one analysis result. Deleting the result cascades to its category scores.
4. **toxicity_categories 1 — N analysis_category_scores.** Each category score references one category. A category cannot be deleted while referenced by a score unless the dependent rows are removed first.
5. The many-to-many association between analysis results and toxicity categories is implemented through `analysis_category_scores`. The pair `(analysis_result_id, category_id)` is unique.

## Additional database rules

- Primary keys are generated identity `BIGINT` values.
- `videos.youtube_video_id` and `toxicity_categories.category_code` are unique.
- `comments` has a unique constraint on `(source, external_id)` to prevent duplicate imports. Since `external_id` is nullable, PostgreSQL permits multiple rows with a NULL external ID.
- `comments.source` is stored as a string enum: `TEXT`, `YOUTUBE` or `DEMO`.
- Indexes are defined for `comments.video_id`, `analysis_results.analyzed_at` and `analysis_results.is_toxic`.
- Scores are stored as `DOUBLE PRECISION`; range validation is performed by application/model logic, not by a CHECK constraint in this migration.

## Notes for the project report

The `toxicity_categories` and `analysis_category_scores` tables support category-level classification. The current migration comment notes that the present model may return only a single `toxic` label, so these tables can remain empty until multi-category predictions are supplied. They are nevertheless part of the implemented database schema.

**Source of truth:** `backend/src/main/resources/db/migration/V1__init.sql`.
