package com.toxiccomment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.entity.CommentSource;
import com.toxiccomment.exception.ApiException;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlPrediction;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalysisServiceTest {
    @Mock MlClient ml;
    @Mock AnalysisStorageService storage;
    @InjectMocks AnalysisService service;

    private static MlPrediction pred(boolean toxic, double score) {
        return new MlPrediction(toxic, score, Math.max(score, 1 - score), List.of(), "test-model");
    }

    private static CommentDto dto(boolean toxic, double score) {
        return new CommentDto(1L, "t", null, null, CommentSource.TEXT, null, null, toxic, score, score, "test-model",
                Instant.now(), List.of(), "e");
    }

    @Test
    void analyzeText_success_callsMlThenStoresResult() {
        MlPrediction p = pred(true, 0.96);
        when(ml.predict("You are absolutely stupid!")).thenReturn(p);
        when(storage.saveText("You are absolutely stupid!", p)).thenReturn(dto(true, 0.96));

        CommentDto result = service.analyzeText("You are absolutely stupid!");

        assertThat(result.toxic()).isTrue();
        assertThat(result.score()).isEqualTo(0.96);
        verify(ml).predict("You are absolutely stupid!");
        verify(storage).saveText("You are absolutely stupid!", p);
    }

    @Test
    void analyzeText_trimsWhitespace() {
        MlPrediction p = pred(false, 0.02);
        when(ml.predict("hi")).thenReturn(p);
        when(storage.saveText("hi", p)).thenReturn(dto(false, 0.02));
        assertThat(service.analyzeText("  hi \n").toxic()).isFalse();
    }

    @Test
    void analyzeText_nonToxic_isClassifiedAsSafe() {
        MlPrediction p = pred(false, 0.03);
        when(ml.predict("Great video!")).thenReturn(p);
        when(storage.saveText("Great video!", p)).thenReturn(dto(false, 0.03));
        assertThat(service.analyzeText("Great video!").toxic()).isFalse();
    }

    @Test
    void analyzeText_blankText_isRejected_withoutCallingMl() {
        for (String blank : new String[]{null, "", "   ", "\n\t"}) {
            assertThatThrownBy(() -> service.analyzeText(blank))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("EMPTY_TEXT"));
        }
        verifyNoInteractions(ml, storage);
    }

    @Test
    void analyzeText_mlServiceError_propagates_andNothingIsStored() {
        when(ml.predict("hello")).thenThrow(ApiException.mlUnavailable("нет соединения", null));

        assertThatThrownBy(() -> service.analyzeText("hello"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("ML_SERVICE_UNAVAILABLE"));
        verifyNoInteractions(storage);
    }
}
