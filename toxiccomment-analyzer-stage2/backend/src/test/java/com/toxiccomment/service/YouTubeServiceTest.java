package com.toxiccomment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.toxiccomment.config.AppProperties;
import com.toxiccomment.dto.YouTubeDtos.VideoDto;
import com.toxiccomment.dto.YouTubeDtos.YouTubeAnalysisResponse;
import com.toxiccomment.entity.CommentSource;
import com.toxiccomment.exception.ApiException;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlPrediction;
import com.toxiccomment.integration.youtube.RawComment;
import com.toxiccomment.integration.youtube.VideoMeta;
import com.toxiccomment.integration.youtube.YouTubeClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class YouTubeServiceTest {
    private static final String ID = "dQw4w9WgXcQ";
    private static final String URL = "https://youtu.be/" + ID;

    @Mock YouTubeClient yt;
    @Mock MlClient ml;
    @Mock AnalysisStorageService storage;
    @Mock VideoService videoService;
    @Captor ArgumentCaptor<List<RawComment>> savedRaws;

    private final AppProperties props = new AppProperties(
            new AppProperties.Ml("http://ml", Duration.ofSeconds(1), Duration.ofSeconds(1)),
            new AppProperties.YouTube("k", "http://yt", 200, 1000));
    private YouTubeService service;
    private final VideoMeta meta = new VideoMeta(ID, "Title", "Chan", "https://www.youtube.com/watch?v=" + ID);

    @BeforeEach
    void init() {
        service = new YouTubeService(yt, ml, storage, videoService, props);
    }

    private static RawComment raw(String id, String text) {
        return new RawComment(id, text, "author", Instant.now());
    }

    private static MlPrediction pred(boolean toxic, double score) {
        return new MlPrediction(toxic, score, Math.max(score, 1 - score), List.of(), "test-model");
    }

    @Test
    void analyze_fetchesComments_runsMl_andSaves() {
        when(yt.isConfigured()).thenReturn(true);
        when(yt.fetchVideo(ID)).thenReturn(meta);
        when(yt.fetchComments(ID, 200)).thenReturn(List.of(raw("c1", "hello"), raw("c2", "you idiot"), raw("c3", "https://spam.example/x")));
        when(ml.predictBatch(List.of("hello", "you idiot"))).thenReturn(List.of(pred(false, 0.02), pred(true, 0.97)));
        when(storage.saveBatch(eq(meta), eq(CommentSource.YOUTUBE), anyList(), anyList())).thenReturn(new SaveOutcome(2, 0, 5L, List.of()));
        VideoDto vd = new VideoDto(5L, ID, "Title", "Chan", "u", Instant.now(), 2, 1, 1, 50.0);
        when(videoService.get(5L)).thenReturn(vd);

        YouTubeAnalysisResponse resp = service.analyze(URL, null);

        assertThat(resp.fetched()).isEqualTo(3);
        assertThat(resp.created()).isEqualTo(2);
        assertThat(resp.skipped()).isEqualTo(1);      // комментарий из одной ссылки не отправляется в ML
        assertThat(resp.video()).isEqualTo(vd);
        verify(storage).saveBatch(eq(meta), eq(CommentSource.YOUTUBE), savedRaws.capture(), anyList());
        assertThat(savedRaws.getValue()).extracting(RawComment::externalId).containsExactly("c1", "c2");
    }

    @Test
    void analyze_withoutApiKey_failsClearly_andNeverCallsYouTubeOrMl() {
        when(yt.isConfigured()).thenReturn(false);
        assertThatThrownBy(() -> service.analyze(URL, 50))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("YOUTUBE_API_KEY_MISSING"));
        verify(yt, never()).fetchVideo(any());
        verifyNoInteractions(ml, storage);
    }

    @Test
    void analyze_invalidUrl_isRejectedBeforeAnyCall() {
        assertThatThrownBy(() -> service.analyze("https://example.com/video", 50))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("INVALID_YOUTUBE_URL"));
        verifyNoInteractions(yt, ml, storage);
    }

    @Test
    void analyze_commentsDisabled_propagates_andNothingIsSaved() {
        when(yt.isConfigured()).thenReturn(true);
        when(yt.fetchVideo(ID)).thenReturn(meta);
        when(yt.fetchComments(ID, 200)).thenThrow(ApiException.commentsDisabled());
        assertThatThrownBy(() -> service.analyze(URL, null))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("COMMENTS_DISABLED"));
        verifyNoInteractions(ml, storage);
    }

    @Test
    void analyze_maxCommentsAboveLimit_isRejected() {
        assertThatThrownBy(() -> service.analyze(URL, 5000))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("INVALID_MAX_COMMENTS"));
        verifyNoInteractions(yt, ml);
    }

    @Test
    void analyze_duplicateCommentIds_areAnalyzedOnce() {
        when(yt.isConfigured()).thenReturn(true);
        when(yt.fetchVideo(ID)).thenReturn(meta);
        when(yt.fetchComments(ID, 10)).thenReturn(List.of(raw("c1", "same"), raw("c1", "same")));
        when(ml.predictBatch(List.of("same"))).thenReturn(List.of(pred(false, 0.1)));
        when(storage.saveBatch(any(), any(), anyList(), anyList())).thenReturn(new SaveOutcome(1, 0, 5L, List.of()));
        when(videoService.get(5L)).thenReturn(new VideoDto(5L, ID, "T", "C", "u", Instant.now(), 1, 0, 1, 0.0));

        service.analyze(URL, 10);

        verify(ml).predictBatch(List.of("same"));
    }

    @Test
    void analyze_mlFailure_propagates_andNothingIsSaved() {
        when(yt.isConfigured()).thenReturn(true);
        when(yt.fetchVideo(ID)).thenReturn(meta);
        when(yt.fetchComments(ID, 200)).thenReturn(List.of(raw("c1", "hello")));
        when(ml.predictBatch(anyList())).thenThrow(ApiException.mlUnavailable("down", null));
        assertThatThrownBy(() -> service.analyze(URL, null))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("ML_SERVICE_UNAVAILABLE"));
        verifyNoInteractions(storage);
    }
}
