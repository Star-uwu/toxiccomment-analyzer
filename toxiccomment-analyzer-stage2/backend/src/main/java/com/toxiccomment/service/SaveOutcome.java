package com.toxiccomment.service;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import java.util.List;

public record SaveOutcome(int created, int updated, Long videoId, List<CommentDto> comments) {}
