package com.toxiccomment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toxiccomment.dto.AnalysisDtos.DemoResponse;
import com.toxiccomment.entity.CommentSource;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlPrediction;
import com.toxiccomment.integration.youtube.RawComment;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DemoServiceTest {
    @Mock MlClient ml;
    @Mock AnalysisStorageService storage;
    @Captor ArgumentCaptor<List<RawComment>> raws;

    @Test
    @SuppressWarnings("unchecked")
    void demo_sendsPreparedTextsToRealMlClient_andStoresThemAsDemo() {
        // «ML» возвращает по одному результату на каждый текст
        when(ml.predictBatch(anyList())).thenAnswer(inv ->
                ((List<String>) inv.getArgument(0)).stream()
                        .map(t -> new MlPrediction(t.contains("idiot"), t.contains("idiot") ? 0.9 : 0.1, 0.9, List.of(), "m")).toList());
        when(storage.saveBatch(isNull(), eq(CommentSource.DEMO), anyList(), anyList())).thenReturn(new SaveOutcome(14, 0, null, List.of()));

        DemoResponse resp = new DemoService(ml, storage, new ObjectMapper()).run();

        verify(storage).saveBatch(isNull(), eq(CommentSource.DEMO), raws.capture(), anyList());
        assertThat(raws.getValue()).hasSizeGreaterThanOrEqualTo(10);
        assertThat(raws.getValue()).allSatisfy(r -> assertThat(r.externalId()).startsWith("demo-"));
        assertThat(raws.getValue()).extracting(RawComment::text).anyMatch(t -> t.contains("Спасибо"));     // есть русские
        assertThat(raws.getValue()).extracting(RawComment::text).anyMatch(t -> t.contains("Great video")); // и английские
        assertThat(resp.mode()).isEqualTo("DEMO");
        assertThat(resp.notice()).contains("не реальные комментарии YouTube");
        assertThat(resp.analyzed()).isEqualTo(raws.getValue().size());
    }
}
