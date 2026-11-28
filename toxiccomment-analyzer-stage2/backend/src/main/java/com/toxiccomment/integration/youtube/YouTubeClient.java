package com.toxiccomment.integration.youtube;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.toxiccomment.config.AppProperties;
import com.toxiccomment.exception.ApiException;
import java.net.URI;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

/**
 * Клиент официального YouTube Data API v3 (videos.list, commentThreads.list).
 * Никакого парсинга страниц. Каждый запрос стоит 1 единицу квоты. Ключ в логи не пишется.
 */
@Component
public class YouTubeClient {
    private static final int PAGE_SIZE = 100;

    private final RestClient http;
    private final String apiKey;
    private final ObjectMapper mapper;

    @Autowired
    public YouTubeClient(AppProperties props, ObjectMapper mapper) {
        this(buildHttp(props), props.youtube().apiKey(), mapper);
    }

    /** Для тестов. */
    YouTubeClient(RestClient http, String apiKey, ObjectMapper mapper) {
        this.http = http;
        this.apiKey = apiKey;
        this.mapper = mapper;
    }

    private static RestClient buildHttp(AppProperties props) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5000);
        f.setReadTimeout(30000);
        return RestClient.builder().baseUrl(props.youtube().baseUrl()).requestFactory(f).build();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public VideoMeta fetchVideo(String videoId) {
        JsonNode root = get(u -> u.path("/videos").queryParam("part", "snippet")
                .queryParam("id", videoId).queryParam("key", apiKey).build());
        JsonNode items = root.path("items");
        if (!items.isArray() || items.isEmpty()) throw ApiException.videoNotFound();
        JsonNode sn = items.get(0).path("snippet");
        return new VideoMeta(videoId, sn.path("title").asText(videoId), sn.path("channelTitle").asText(""),
                "https://www.youtube.com/watch?v=" + videoId);
    }

    /** Комментарии верхнего уровня, не более {@code max}, с учётом пагинации. */
    public List<RawComment> fetchComments(String videoId, int max) {
        List<RawComment> out = new ArrayList<>();
        String token = null;
        do {
            final int pageSize = Math.min(PAGE_SIZE, max - out.size());
            final String pageToken = token;
            JsonNode root = get(u -> {
                UriBuilder b = u.path("/commentThreads").queryParam("part", "snippet")
                        .queryParam("videoId", videoId).queryParam("maxResults", pageSize)
                        .queryParam("order", "time").queryParam("textFormat", "plainText")
                        .queryParam("key", apiKey);
                if (pageToken != null) b.queryParam("pageToken", pageToken);
                return b.build();
            });
            for (JsonNode item : root.path("items")) {
                JsonNode top = item.path("snippet").path("topLevelComment");
                JsonNode sn = top.path("snippet");
                String id = top.path("id").asText(item.path("id").asText(""));
                String text = sn.path("textOriginal").asText(sn.path("textDisplay").asText(""));
                if (id.isBlank()) continue;
                out.add(new RawComment(id, text, sn.path("authorDisplayName").asText(null), parseInstant(sn.path("publishedAt").asText(null))));
                if (out.size() >= max) break;
            }
            token = root.path("nextPageToken").asText(null);
        } while (token != null && !token.isBlank() && out.size() < max);
        return out;
    }

    private JsonNode get(Function<UriBuilder, URI> uri) {
        try {
            String body = http.get().uri(uri).retrieve().body(String.class);
            return mapper.readTree(body == null ? "{}" : body);
        } catch (RestClientResponseException e) {
            throw mapError(e);
        } catch (ResourceAccessException e) {
            throw ApiException.youtubeError("нет соединения с YouTube API", e);
        } catch (JsonProcessingException e) {
            throw ApiException.youtubeError("некорректный ответ", e);
        } catch (RestClientException e) {
            throw ApiException.youtubeError("ошибка запроса", e);
        }
    }

    private ApiException mapError(RestClientResponseException e) {
        String reason = "";
        String message = "";
        try {
            JsonNode err = mapper.readTree(e.getResponseBodyAsString()).path("error");
            reason = err.path("errors").path(0).path("reason").asText("");
            message = err.path("message").asText("");
        } catch (Exception ignored) { /* тело не JSON */ }

        switch (reason) {
            case "commentsDisabled":
                return ApiException.commentsDisabled();
            case "quotaExceeded": case "dailyLimitExceeded": case "rateLimitExceeded": case "userRateLimitExceeded":
                return ApiException.quotaExceeded();
            case "videoNotFound": case "notFound":
                return ApiException.videoNotFound();
            case "keyInvalid":
                return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "YOUTUBE_API_KEY_INVALID",
                        "YouTube отклонил API-ключ. Проверьте YOUTUBE_API_KEY.", e);
            case "accessNotConfigured":
                return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "YOUTUBE_API_NOT_ENABLED",
                        "YouTube Data API v3 не включён для проекта этого ключа (Google Cloud Console).", e);
            default:
                if (message.contains("API key not valid")) {
                    return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "YOUTUBE_API_KEY_INVALID",
                            "YouTube отклонил API-ключ. Проверьте YOUTUBE_API_KEY.", e);
                }
                return ApiException.youtubeError("HTTP " + e.getStatusCode().value()
                        + (reason.isBlank() ? "" : " (" + reason + ")"), e);
        }
    }

    private static Instant parseInstant(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Instant.parse(s); } catch (DateTimeParseException e) { return null; }
    }
}
