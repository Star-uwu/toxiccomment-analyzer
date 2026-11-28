package com.toxiccomment.dto;

import com.toxiccomment.entity.CommentSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class AnalysisDtos {
    private AnalysisDtos() {}

    public record TextAnalyzeRequest(
            @NotBlank(message = "Текст не должен быть пустым")
            @Size(max = 5000, message = "Максимальная длина текста — 5000 символов")
            String text) {}

    public record CategoryScoreDto(String code, String name, double score) {}

    /** Результат анализа одного комментария (Entity наружу не отдаётся). */
    public record CommentDto(
            Long id, String text, String authorName, Instant publishedAt, CommentSource source,
            Long videoId, String videoTitle,
            boolean toxic, double score, double confidence, String modelName, Instant analyzedAt,
            List<CategoryScoreDto> categories, String explanation) {}

    public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {}

    public record DemoResponse(String mode, String notice, int analyzed, long toxic, List<CommentDto> comments) {}
}
