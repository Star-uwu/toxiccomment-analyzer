package com.toxiccomment.service;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.dto.AnalysisDtos.PageResponse;
import com.toxiccomment.entity.AnalysisResult;
import com.toxiccomment.exception.ApiException;
import com.toxiccomment.mapper.CommentMapper;
import com.toxiccomment.repository.AnalysisResultRepository;
import com.toxiccomment.specification.CommentFilter;
import com.toxiccomment.specification.CommentSpecifications;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {
    /** Допустимые ключи сортировки → свойства сущности. */
    private static final Map<String, String> SORTABLE = Map.of(
            "analyzedAt", "analyzedAt",
            "score", "score",
            "published", "comment.publishedAt");

    private final AnalysisResultRepository results;
    private final CommentMapper mapper;

    public CommentService(AnalysisResultRepository results, CommentMapper mapper) {
        this.results = results;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<CommentDto> search(CommentFilter filter, int page, int size, String sortBy, String direction) {
        if (page < 0 || size < 1 || size > 100) {
            throw ApiException.badRequest("INVALID_PAGING", "page >= 0, size от 1 до 100");
        }
        String property = SORTABLE.get(sortBy);
        if (property == null) {
            throw ApiException.badRequest("INVALID_SORT", "sortBy: analyzedAt, score или published");
        }
        Sort.Direction dir;
        if ("asc".equalsIgnoreCase(direction)) dir = Sort.Direction.ASC;
        else if ("desc".equalsIgnoreCase(direction)) dir = Sort.Direction.DESC;
        else throw ApiException.badRequest("INVALID_SORT", "direction: asc или desc");

        Sort sort = Sort.by(dir, property).and(Sort.by(Sort.Direction.DESC, "id"));   // id — стабильная пагинация
        Page<AnalysisResult> p = results.findAll(CommentSpecifications.filter(filter), PageRequest.of(page, size, sort));
        return new PageResponse<>(p.getContent().stream().map(mapper::toDto).toList(),
                page, size, p.getTotalElements(), p.getTotalPages());
    }

    @Transactional(readOnly = true)
    public CommentDto get(Long commentId) {
        return results.findByCommentId(commentId).map(mapper::toDto)
                .orElseThrow(() -> ApiException.notFound("COMMENT_NOT_FOUND", "Комментарий с id " + commentId + " не найден"));
    }
}
