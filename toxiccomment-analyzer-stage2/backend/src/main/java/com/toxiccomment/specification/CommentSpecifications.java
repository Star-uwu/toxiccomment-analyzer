package com.toxiccomment.specification;

import com.toxiccomment.entity.AnalysisCategoryScore;
import com.toxiccomment.entity.AnalysisResult;
import com.toxiccomment.entity.Comment;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class CommentSpecifications {
    private CommentSpecifications() {}

    public static Specification<AnalysisResult> filter(CommentFilter f) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            Join<AnalysisResult, Comment> comment = root.join("comment");

            if (f.q() != null && !f.q().isBlank()) {
                String pattern = "%" + escapeLike(f.q().trim().toLowerCase()) + "%";
                ps.add(cb.like(cb.lower(comment.<String>get("text")), pattern, '\\'));
            }
            if (f.toxic() != null) ps.add(cb.equal(root.get("toxic"), f.toxic()));
            if (f.source() != null) ps.add(cb.equal(comment.get("source"), f.source()));
            if (f.videoId() != null) ps.add(cb.equal(comment.get("video").get("id"), f.videoId()));
            if (f.category() != null && !f.category().isBlank()) {
                Subquery<Long> sq = query.subquery(Long.class);
                Root<AnalysisCategoryScore> s = sq.from(AnalysisCategoryScore.class);
                sq.select(s.get("id")).where(
                        cb.equal(s.get("result"), root),
                        cb.equal(s.get("category").get("code"), f.category()));
                ps.add(cb.exists(sq));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
