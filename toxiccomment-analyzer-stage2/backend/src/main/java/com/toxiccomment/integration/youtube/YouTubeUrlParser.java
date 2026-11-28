package com.toxiccomment.integration.youtube;

import com.toxiccomment.exception.ApiException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;
import java.util.regex.Pattern;

/** Извлечение YouTube Video ID из ссылки (watch, youtu.be, shorts, embed, live). */
public final class YouTubeUrlParser {
    private static final Pattern ID = Pattern.compile("^[A-Za-z0-9_-]{11}$");
    private static final Set<String> ID_PREFIXES = Set.of("shorts", "embed", "live", "v");

    private YouTubeUrlParser() {}

    public static String extractVideoId(String input) {
        if (input == null || input.isBlank()) throw ApiException.invalidYoutubeUrl();
        String s = input.trim();
        if (ID.matcher(s).matches()) return s;   // допускаем «голый» ID

        URI uri;
        try {
            uri = new URI(s.contains("://") ? s : "https://" + s);
        } catch (URISyntaxException e) {
            throw ApiException.invalidYoutubeUrl();
        }
        String host = uri.getHost();
        if (host == null) throw ApiException.invalidYoutubeUrl();
        host = host.toLowerCase();
        if (host.startsWith("www.")) host = host.substring(4);
        else if (host.startsWith("m.")) host = host.substring(2);
        else if (host.startsWith("music.")) host = host.substring(6);

        String path = uri.getPath() == null ? "" : uri.getPath();
        String candidate = null;
        if (host.equals("youtu.be")) {
            String[] seg = segments(path);
            if (seg.length >= 1) candidate = seg[0];
        } else if (host.equals("youtube.com") || host.equals("youtube-nocookie.com")) {
            if (path.equals("/watch")) {
                candidate = queryParam(uri.getRawQuery(), "v");
            } else {
                String[] seg = segments(path);
                if (seg.length >= 2 && ID_PREFIXES.contains(seg[0])) candidate = seg[1];
            }
        }
        if (candidate != null && ID.matcher(candidate).matches()) return candidate;
        throw ApiException.invalidYoutubeUrl();
    }

    private static String[] segments(String path) {
        String p = path.startsWith("/") ? path.substring(1) : path;
        return p.isEmpty() ? new String[0] : p.split("/");
    }

    private static String queryParam(String rawQuery, String name) {
        if (rawQuery == null) return null;
        for (String pair : rawQuery.split("&")) {
            int i = pair.indexOf('=');
            if (i > 0 && pair.substring(0, i).equals(name)) return pair.substring(i + 1);
        }
        return null;
    }
}
