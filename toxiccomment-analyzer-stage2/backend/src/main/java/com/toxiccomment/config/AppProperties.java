package com.toxiccomment.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Настройки приложения из application.yml / переменных окружения. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Ml ml, YouTube youtube) {

    public record Ml(String baseUrl, Duration connectTimeout, Duration readTimeout) {}

    public record YouTube(String apiKey, String baseUrl, int defaultMaxComments, int maxCommentsLimit) {}
}
