package com.toxiccomment.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextUtilsTest {
    @Test
    void emptyAndLinkOnlyTexts_areNotAnalyzable() {
        assertThat(TextUtils.isAnalyzable(null)).isFalse();
        assertThat(TextUtils.isAnalyzable("")).isFalse();
        assertThat(TextUtils.isAnalyzable("  \n ")).isFalse();
        assertThat(TextUtils.isAnalyzable("https://example.com/x")).isFalse();
        assertThat(TextUtils.isAnalyzable("<br>")).isFalse();
    }

    @Test
    void realTexts_areAnalyzable() {
        assertThat(TextUtils.isAnalyzable("привет")).isTrue();
        assertThat(TextUtils.isAnalyzable("👍")).isTrue();
        assertThat(TextUtils.isAnalyzable("see https://example.com ok")).isTrue();
    }

    @Test
    void truncate_limitsLength() {
        assertThat(TextUtils.truncate("abcdef", 3)).isEqualTo("abc");
        assertThat(TextUtils.truncate("ab", 3)).isEqualTo("ab");
        assertThat(TextUtils.truncate(null, 3)).isNull();
    }
}
