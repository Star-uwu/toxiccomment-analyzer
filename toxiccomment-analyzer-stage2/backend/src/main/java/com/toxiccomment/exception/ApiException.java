package com.toxiccomment.exception;

import org.springframework.http.HttpStatus;

/** Ожидаемая ошибка API: HTTP-статус + машинный код + понятное сообщение. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public ApiException(HttpStatus status, String code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }
    public static ApiException notFound(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message);
    }
    public static ApiException mlUnavailable(String detail, Throwable cause) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ML_SERVICE_UNAVAILABLE",
                "ML-сервис недоступен: " + detail, cause);
    }
    public static ApiException youtubeNotConfigured() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "YOUTUBE_API_KEY_MISSING",
                "Ключ YouTube Data API не настроен. Задайте YOUTUBE_API_KEY в файле .env и перезапустите backend. "
                        + "Ручной анализ текста и Demo-режим работают без ключа.");
    }
    public static ApiException invalidYoutubeUrl() {
        return badRequest("INVALID_YOUTUBE_URL",
                "Не удалось распознать ссылку на YouTube-видео. Примеры: https://www.youtube.com/watch?v=ID, https://youtu.be/ID");
    }
    public static ApiException videoNotFound() {
        return notFound("VIDEO_NOT_FOUND", "Видео не найдено или недоступно (приватное/удалённое).");
    }
    public static ApiException commentsDisabled() {
        return new ApiException(HttpStatus.FORBIDDEN, "COMMENTS_DISABLED", "У этого видео отключены комментарии.");
    }
    public static ApiException quotaExceeded() {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "YOUTUBE_QUOTA_EXCEEDED",
                "Исчерпана суточная квота YouTube Data API. Попробуйте завтра или уменьшите число комментариев.");
    }
    public static ApiException youtubeError(String detail, Throwable cause) {
        return new ApiException(HttpStatus.BAD_GATEWAY, "YOUTUBE_API_ERROR", "Ошибка YouTube Data API: " + detail, cause);
    }
}
