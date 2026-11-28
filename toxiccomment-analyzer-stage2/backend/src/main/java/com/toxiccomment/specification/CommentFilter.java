package com.toxiccomment.specification;

import com.toxiccomment.entity.CommentSource;

public record CommentFilter(String q, Boolean toxic, CommentSource source, Long videoId, String category) {}
