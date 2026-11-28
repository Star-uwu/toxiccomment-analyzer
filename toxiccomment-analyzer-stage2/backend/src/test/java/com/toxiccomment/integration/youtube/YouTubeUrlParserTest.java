package com.toxiccomment.integration.youtube;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.toxiccomment.exception.ApiException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class YouTubeUrlParserTest {
    private static final String ID = "dQw4w9WgXcQ";

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ?t=10",
            "https://www.youtube.com/shorts/dQw4w9WgXcQ",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ&list=abc",
            "youtube.com/embed/dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ?feature=share",
            "  https://www.youtube.com/watch?v=dQw4w9WgXcQ  ",
            "dQw4w9WgXcQ"})
    void extractsVideoId(String url) {
        assertThat(YouTubeUrlParser.extractVideoId(url)).isEqualTo(ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "   ", "not a url",
            "https://example.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/watch",
            "https://www.youtube.com/watch?v=short",
            "https://www.youtube.com/channel/UC1234567890",
            "https://www.youtube.com/",
            "https://youtu.be/"})
    void rejectsInvalidUrls(String url) {
        assertThatThrownBy(() -> YouTubeUrlParser.extractVideoId(url))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("INVALID_YOUTUBE_URL"));
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> YouTubeUrlParser.extractVideoId(null)).isInstanceOf(ApiException.class);
    }
}
