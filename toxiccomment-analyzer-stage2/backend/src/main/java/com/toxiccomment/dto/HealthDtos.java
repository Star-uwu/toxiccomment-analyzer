package com.toxiccomment.dto;

import java.time.Instant;
import java.util.List;

public final class HealthDtos {
    private HealthDtos() {}

    public record DatabaseHealth(String status, String error) {}

    public record MlHealthDto(String status, String modelName, boolean modelLoaded, String device,
                              List<String> labels, List<String> declaredLanguages, String error) {}

    public record YouTubeHealth(boolean configured) {}

    /** Только несекретная конфигурация. */
    public record ConfigInfo(String mlServiceUrl, int youtubeDefaultMaxComments, int youtubeMaxCommentsLimit) {}

    public record HealthDto(String status, Instant timestamp, DatabaseHealth database, MlHealthDto mlService,
                            YouTubeHealth youtube, ConfigInfo config) {}
}
