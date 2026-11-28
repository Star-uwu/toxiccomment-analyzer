package com.toxiccomment.integration.youtube;

import java.time.Instant;

/** Комментарий до анализа (из YouTube или Demo). */
public record RawComment(String externalId, String text, String authorName, Instant publishedAt) {}
