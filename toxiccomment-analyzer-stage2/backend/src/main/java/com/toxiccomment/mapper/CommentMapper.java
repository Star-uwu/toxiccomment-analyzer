package com.toxiccomment.mapper;

import com.toxiccomment.dto.AnalysisDtos.CategoryScoreDto;
import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.entity.AnalysisResult;
import com.toxiccomment.entity.Comment;
import com.toxiccomment.entity.Video;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Entity → DTO. Вызывать внутри транзакции (ленивые связи). */
@Component
public class CommentMapper {

    public CommentDto toDto(AnalysisResult r) {
        Comment c = r.getComment();
        Video v = c.getVideo();
        List<CategoryScoreDto> cats = r.getCategoryScores().stream()
                .map(s -> new CategoryScoreDto(s.getCategory().getCode(), s.getCategory().getName(), s.getScore()))
                .sorted(Comparator.comparingDouble(CategoryScoreDto::score).reversed())
                .toList();
        return new CommentDto(c.getId(), c.getText(), c.getAuthorName(), c.getPublishedAt(), c.getSource(),
                v == null ? null : v.getId(), v == null ? null : v.getTitle(),
                r.isToxic(), r.getScore(), r.getConfidence(), r.getModelName(), r.getAnalyzedAt(),
                cats, explanation(r, cats));
    }

    /** Объяснение строится только из реальных выходов модели. */
    static String explanation(AnalysisResult r, List<CategoryScoreDto> cats) {
        long pct = Math.round(r.getScore() * 100);
        StringBuilder sb = new StringBuilder("Модель ").append(r.getModelName())
                .append(" оценила вероятность токсичности в ").append(pct).append("%");
        sb.append(r.isToxic()
                ? " — это выше порога модели, комментарий классифицирован как токсичный."
                : " — это ниже порога модели, комментарий классифицирован как безопасный.");
        if (!cats.isEmpty()) {
            sb.append(" Дополнительно обнаружены категории: ")
              .append(cats.stream().map(c -> c.name() + " (" + Math.round(c.score() * 100) + "%)")
                      .collect(Collectors.joining(", "))).append(".");
        }
        return sb.toString();
    }
}
