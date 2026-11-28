package com.toxiccomment.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.toxiccomment.dto.AnalysisDtos.CategoryScoreDto;
import com.toxiccomment.entity.AnalysisResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommentMapperTest {
    private static AnalysisResult result(boolean toxic, double score) {
        AnalysisResult r = new AnalysisResult();
        r.setToxic(toxic);
        r.setScore(score);
        r.setModelName("test-model");
        return r;
    }

    @Test
    void explanation_forToxic_usesRealScore() {
        String e = CommentMapper.explanation(result(true, 0.96), List.of());
        assertThat(e).contains("96%").contains("токсичный").contains("test-model");
    }

    @Test
    void explanation_forSafe_usesRealScore() {
        String e = CommentMapper.explanation(result(false, 0.03), List.of());
        assertThat(e).contains("3%").contains("безопасный");
    }

    @Test
    void explanation_listsCategoriesOnlyWhenModelReturnedThem() {
        assertThat(CommentMapper.explanation(result(true, 0.9), List.of())).doesNotContain("категории");
        String e = CommentMapper.explanation(result(true, 0.9), List.of(new CategoryScoreDto("insult", "Insult", 0.87)));
        assertThat(e).contains("Insult (87%)");
    }
}
