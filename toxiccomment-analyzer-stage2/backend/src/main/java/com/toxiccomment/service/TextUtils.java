package com.toxiccomment.service;

import java.util.regex.Pattern;

public final class TextUtils {
    private static final Pattern HTML = Pattern.compile("<[^>]+>");
    private static final Pattern URL = Pattern.compile("https?://\\S+|www\\.\\S+", Pattern.CASE_INSENSITIVE);
    private static final Pattern INVISIBLE = Pattern.compile("[\\u200b\\u200c\\u200d\\u2060\\ufeff\\s]+");

    private TextUtils() {}

    /**
     * Есть ли в тексте что анализировать. ML-сервис отклоняет весь пакет, если один текст пуст
     * после очистки (например, комментарий из одной ссылки) — такие тексты отсеиваем заранее.
     */
    public static boolean isAnalyzable(String text) {
        if (text == null) return false;
        String s = HTML.matcher(text).replaceAll(" ");
        s = URL.matcher(s).replaceAll(" ");
        s = INVISIBLE.matcher(s).replaceAll("");
        return !s.isEmpty();
    }

    public static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
