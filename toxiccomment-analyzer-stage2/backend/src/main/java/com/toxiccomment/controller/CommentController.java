package com.toxiccomment.controller;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.dto.AnalysisDtos.PageResponse;
import com.toxiccomment.entity.CommentSource;
import com.toxiccomment.service.CommentService;
import com.toxiccomment.specification.CommentFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/comments")
@Tag(name = "Comments")
public class CommentController {
    private final CommentService service;

    public CommentController(CommentService service) { this.service = service; }

    @Operation(summary = "Поиск и фильтрация комментариев",
            description = "sortBy: analyzedAt | score | published; direction: asc | desc; size ≤ 100.")
    @GetMapping
    public PageResponse<CommentDto> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean toxic,
            @RequestParam(required = false) CommentSource source,
            @RequestParam(required = false) Long videoId,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "analyzedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(new CommentFilter(q, toxic, source, videoId, category), page, size, sortBy, direction);
    }

    @Operation(summary = "Подробный результат анализа комментария")
    @GetMapping("/{id}")
    public CommentDto get(@PathVariable Long id) {
        return service.get(id);
    }
}
