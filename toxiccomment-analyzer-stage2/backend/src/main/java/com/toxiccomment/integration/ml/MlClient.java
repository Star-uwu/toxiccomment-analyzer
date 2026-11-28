package com.toxiccomment.integration.ml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.toxiccomment.config.AppProperties;
import com.toxiccomment.exception.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** HTTP-клиент Python ML-сервиса. Никаких заглушек: при сбое бросает ApiException. */
@Component
public class MlClient {
    private static final Logger log = LoggerFactory.getLogger(MlClient.class);
    static final int CHUNK_SIZE = 32;   // ML-сервис принимает не более 64 текстов за запрос
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestClient http;

    @Autowired
    public MlClient(AppProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) props.ml().connectTimeout().toMillis());
        factory.setReadTimeout((int) props.ml().readTimeout().toMillis());
        this.http = RestClient.builder().baseUrl(props.ml().baseUrl()).requestFactory(factory).build();
    }

    /** Для тестов (MockRestServiceServer). */
    MlClient(RestClient http) {
        this.http = http;
    }

    public MlPrediction predict(String text) {
        return call(() -> http.post().uri("/predict").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("text", text)).retrieve().body(MlPrediction.class));
    }

    /** Пакетный анализ; порядок результатов совпадает с порядком текстов. */
    public List<MlPrediction> predictBatch(List<String> texts) {
        List<MlPrediction> all = new ArrayList<>(texts.size());
        for (int i = 0; i < texts.size(); i += CHUNK_SIZE) {
            List<String> chunk = texts.subList(i, Math.min(i + CHUNK_SIZE, texts.size()));
            MlBatchResponse resp = call(() -> http.post().uri("/predict/batch").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("texts", chunk)).retrieve().body(MlBatchResponse.class));
            if (resp.results() == null || resp.results().size() != chunk.size()) {
                throw ApiException.mlUnavailable("ML-сервис вернул некорректное число результатов", null);
            }
            all.addAll(resp.results());
        }
        return all;
    }

    public MlHealth health() {
        try {
            MlHealth h = http.get().uri("/health").retrieve().body(MlHealth.class);
            return h != null ? h : MlHealth.unreachable("пустой ответ");
        } catch (RestClientException e) {
            log.debug("ML health failed: {}", e.getMessage());
            return MlHealth.unreachable(e.getMessage());
        }
    }

    private <T> T call(Supplier<T> request) {
        try {
            T result = request.get();
            if (result == null) throw ApiException.mlUnavailable("пустой ответ", null);
            return result;
        } catch (RestClientResponseException e) {
            String msg = extractMessage(e.getResponseBodyAsString());
            if (e.getStatusCode().is4xxClientError()) {
                throw ApiException.badRequest("INVALID_TEXT", "ML-сервис отклонил текст: " + msg);
            }
            throw ApiException.mlUnavailable("HTTP " + e.getStatusCode().value() + " — " + msg, e);
        } catch (ResourceAccessException e) {
            throw ApiException.mlUnavailable("нет соединения (" + e.getMessage() + ")", e);
        } catch (RestClientException e) {
            throw ApiException.mlUnavailable("некорректный ответ (" + e.getMessage() + ")", e);
        }
    }

    private static String extractMessage(String body) {
        if (body == null || body.isBlank()) return "без описания";
        try {
            JsonNode n = MAPPER.readTree(body);
            if (n.hasNonNull("message")) return n.get("message").asText();
            if (n.hasNonNull("detail")) return n.get("detail").toString();
        } catch (Exception ignored) { /* не JSON */ }
        return body.length() > 200 ? body.substring(0, 200) : body;
    }
}
