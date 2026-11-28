package com.toxiccomment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class YouTubeDtos {
    private YouTubeDtos() {}

    public record YouTubeAnalyzeRequest(
            @NotBlank(message = "Ссылка не должна быть пустой")
            @Size(max = 500, message = "Слишком длинная ссылка")
            String url,
            @Min(value = 1, message = "Минимум 1 комментарий")
            Integer maxComments) {}

    public record VideoDto(
            Long id, String youtubeVideoId, String title, String channelTitle, String url, Instant analyzedAt,
            long totalComments, long toxicComments, long safeComments, double toxicPercent) {}

    public record YouTubeAnalysisResponse(VideoDto video, int fetched, int created, int updated, int skipped) {}
}
