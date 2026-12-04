package com.toxiccomment.api;
import static org.mockito.Mockito.doThrow;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.toxiccomment.exception.ApiException;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlHealth;
import com.toxiccomment.integration.ml.MlPrediction;
import com.toxiccomment.integration.ml.MlPrediction.MlCategory;
import com.toxiccomment.integration.youtube.RawComment;
import com.toxiccomment.integration.youtube.VideoMeta;
import com.toxiccomment.integration.youtube.YouTubeClient;
import com.toxiccomment.repository.AnalysisResultRepository;
import com.toxiccomment.repository.CommentRepository;
import com.toxiccomment.repository.ToxicityCategoryRepository;
import com.toxiccomment.repository.VideoRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.doThrow;
/**
 * Сквозные тесты: настоящие контроллеры, сервисы, Flyway-миграция и JPA (H2).
 * Подменены только внешние системы: ML-сервис и YouTube API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    private static final String VIDEO_ID = "dQw4w9WgXcQ";

    @Autowired MockMvc mvc;
    @Autowired CommentRepository commentRepository;
    @Autowired VideoRepository videoRepository;
    @Autowired ToxicityCategoryRepository categoryRepository;
    @Autowired AnalysisResultRepository resultRepository;
    @MockBean MlClient ml;
    @MockBean YouTubeClient yt;

    @BeforeEach
    void clean() {
        commentRepository.deleteAll();
        videoRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    private static MlPrediction pred(boolean toxic, double score, MlCategory... cats) {
        return new MlPrediction(toxic, score, Math.max(score, 1 - score), List.of(cats), "test-model");
    }

    private void analyze(String text) throws Exception {
        mvc.perform(post("/api/analyze/text").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"" + text + "\"}")).andExpect(status().isOk());
    }

    @SuppressWarnings("unchecked")
    private void stubBatchByKeyword() {
        when(ml.predictBatch(anyList())).thenAnswer(inv -> ((List<String>) inv.getArgument(0)).stream()
                .map(t -> t.contains("idiot") ? pred(true, 0.95) : pred(false, 0.03)).toList());
    }

    // ---------- анализ текста ----------

    @Test
    void analyzeText_storesResult_andIsVisibleInCommentsAndDashboard() throws Exception {
        when(ml.predict("You are absolutely stupid!")).thenReturn(pred(true, 0.96));

        mvc.perform(post("/api/analyze/text").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"You are absolutely stupid!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toxic").value(true))
                .andExpect(jsonPath("$.score").value(0.96))
                .andExpect(jsonPath("$.source").value("TEXT"))
                .andExpect(jsonPath("$.modelName").value("test-model"))
                .andExpect(jsonPath("$.explanation").value(containsString("96%")));

        assertThat(commentRepository.count()).isEqualTo(1);
        assertThat(resultRepository.count()).isEqualTo(1);

        mvc.perform(get("/api/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].text").value("You are absolutely stupid!"));
        mvc.perform(get("/api/comments").param("q", "STUPID")).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/comments").param("q", "zzz")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/comments").param("toxic", "false")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/comments").param("toxic", "true")).andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(get("/api/dashboard/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.total").value(1))
                .andExpect(jsonPath("$.totals.toxic").value(1))
                .andExpect(jsonPath("$.totals.toxicPercent").value(100.0))
                .andExpect(jsonPath("$.recentToxic[0].text").value("You are absolutely stupid!"))
                .andExpect(jsonPath("$.timeline.length()").value(1));
    }
./start.sh./start.sh
    @Test
    void commentDetails_areAvailableById_and404ForUnknown() throws Exception {
        when(ml.predict("hello")).thenReturn(pred(false, 0.02));
        analyze("hello");
        Long id = commentRepository.findAll().get(0).getId();

        mvc.perform(get("/api/comments/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.toxic").value(false))
                .andExpect(jsonPath("$.explanation").value(containsString("безопасный")));
        mvc.perform(get("/api/comments/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
    }

    @Test
    void analyzeText_persistsOnlyDetectedCategories_andFilterWorks() throws Exception {
        when(ml.predict("insulting")).thenReturn(pred(true, 0.97,
                new MlCategory("toxicity", "Toxicity", "d", 0.97, true),
                new MlCategory("insult", "Insult", "Оскорбление", 0.91, true),
                new MlCategory("threat", "Threat", "Угроза", 0.05, false)));
        analyze("insulting");

        assertThat(categoryRepository.findAll()).extracting("code").containsExactly("insult");
        mvc.perform(get("/api/comments").param("category", "insult"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].categories[0].code").value("insult"));
        mvc.perform(get("/api/comments").param("category", "threat")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/dashboard/statistics"))
                .andExpect(jsonPath("$.categories[0].code").value("insult"))
                .andExpect(jsonPath("$.categories[0].count").value(1));
    }

    @Test
    void analyzeText_blank_returns400() throws Exception {
        mvc.perform(post("/api/analyze/text").contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post("/api/analyze/text").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/analyze/text").contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        assertThat(commentRepository.count()).isZero();
    }

    @Test
    void analyzeText_tooLong_returns400() throws Exception {
        String longText = "a".repeat(5001);
        mvc.perform(post("/api/analyze/text").contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"" + longText + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void analyzeText_mlServiceDown_returns503_andStoresNothing() throws Exception {
        when(ml.predict("hello")).thenThrow(ApiException.mlUnavailable("нет соединения", null));

        mvc.perform(post("/api/analyze/text").contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"hello\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ML_SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.path").value("/api/analyze/text"));
        assertThat(commentRepository.count()).isZero();
    }

    // ---------- пустая БД ----------

    @Test
    void dashboard_withEmptyDatabase_returnsZeros_notFakeData() throws Exception {
        mvc.perform(get("/api/dashboard/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.total").value(0))
                .andExpect(jsonPath("$.totals.toxicPercent").value(0.0))
                .andExpect(jsonPath("$.timeline.length()").value(0))
                .andExpect(jsonPath("$.recentToxic.length()").value(0))
                .andExpect(jsonPath("$.recentVideos.length()").value(0));
        mvc.perform(get("/api/comments")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/youtube/videos")).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void dashboard_invalidDateRange_returns400() throws Exception {
        mvc.perform(get("/api/dashboard/statistics").param("from", "2026-02-01").param("to", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DATE_RANGE"));
        mvc.perform(get("/api/dashboard/statistics").param("from", "not-a-date"))
                .andExpect(status().isBadRequest());
    }

    // ---------- сортировка и фильтры ----------

    @Test
    void comments_sortByScore_andPaging() throws Exception {
        when(ml.predict("a")).thenReturn(pred(false, 0.10));
        when(ml.predict("b")).thenReturn(pred(true, 0.90));
        when(ml.predict("c")).thenReturn(pred(false, 0.40));
        analyze("a"); analyze("b"); analyze("c");

        mvc.perform(get("/api/comments").param("sortBy", "score").param("direction", "asc"))
                .andExpect(jsonPath("$.items[0].text").value("a"))
                .andExpect(jsonPath("$.items[2].text").value("b"));
        mvc.perform(get("/api/comments").param("sortBy", "score").param("direction", "desc").param("size", "2").param("page", "0"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].text").value("b"));
        mvc.perform(get("/api/comments").param("sortBy", "hacker")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/comments").param("size", "1000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/comments").param("source", "NOPE")).andExpect(status().isBadRequest());
    }

    // ---------- YouTube ----------

    @Test
    void youtube_invalidUrl_returns400() throws Exception {
        mvc.perform(post("/api/youtube/analyze").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.com/nope\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_YOUTUBE_URL"));
    }

    @Test
    void youtube_withoutApiKey_returns503_withClearMessage_andTextAnalysisStillWorks() throws Exception {
        // yt.isConfigured() у мока по умолчанию false
        mvc.perform(post("/api/youtube/analyze").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://youtu.be/" + VIDEO_ID + "\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("YOUTUBE_API_KEY_MISSING"))
                .andExpect(jsonPath("$.message").value(containsString("YOUTUBE_API_KEY")));

        when(ml.predict("hello")).thenReturn(pred(false, 0.02));
        analyze("hello");   // ручной анализ работает без ключа
    }

    @Test
    void youtube_import_twice_doesNotCreateDuplicates() throws Exception {
        VideoMeta meta = new VideoMeta(VIDEO_ID, "Test video", "Test channel", "https://www.youtube.com/watch?v=" + VIDEO_ID);
        when(yt.isConfigured()).thenReturn(true);
        when(yt.fetchVideo(VIDEO_ID)).thenReturn(meta);
        when(yt.fetchComments(VIDEO_ID, 200)).thenReturn(List.of(
                new RawComment("yt-1", "Nice video", "Anna", Instant.parse("2026-01-01T10:00:00Z")),
                new RawComment("yt-2", "you idiot", "Bob", Instant.parse("2026-01-02T10:00:00Z"))));
        stubBatchByKeyword();
        String body = "{\"url\":\"https://www.youtube.com/watch?v=" + VIDEO_ID + "\"}";

        mvc.perform(post("/api/youtube/analyze").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.updated").value(0))
                .andExpect(jsonPath("$.video.title").value("Test video"))
                .andExpect(jsonPath("$.video.totalComments").value(2))
                .andExpect(jsonPath("$.video.toxicComments").value(1))
                .andExpect(jsonPath("$.video.toxicPercent").value(50.0));

        mvc.perform(post("/api/youtube/analyze").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.updated").value(2));

        assertThat(commentRepository.count()).isEqualTo(2);
        assertThat(videoRepository.count()).isEqualTo(1);
        assertThat(resultRepository.count()).isEqualTo(2);

        Long videoDbId = videoRepository.findAll().get(0).getId();
        mvc.perform(get("/api/youtube/videos"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].youtubeVideoId").value(VIDEO_ID));
        mvc.perform(get("/api/youtube/videos/" + videoDbId))
                .andExpect(jsonPath("$.totalComments").value(2));
        mvc.perform(get("/api/comments").param("videoId", String.valueOf(videoDbId)).param("source", "YOUTUBE"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[0].videoTitle").value("Test video"));
        mvc.perform(get("/api/youtube/videos/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/reports"))
                .andExpect(jsonPath("$.videos[0].title").value("Test video"))
                .andExpect(jsonPath("$.sources[0].source").value("YOUTUBE"));
    }

    @Test
    void youtube_commentsDisabled_returns403() throws Exception {
        when(yt.isConfigured()).thenReturn(true);
        when(yt.fetchVideo(VIDEO_ID)).thenReturn(new VideoMeta(VIDEO_ID, "T", "C", "u"));
        when(yt.fetchComments(VIDEO_ID, 200)).thenThrow(ApiException.commentsDisabled());
        mvc.perform(post("/api/youtube/analyze").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"" + VIDEO_ID + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COMMENTS_DISABLED"));
        assertThat(commentRepository.count()).isZero();
    }

   @Test
void youtube_videoNotFound_returns404_andQuota_returns429() throws Exception {
    when(yt.isConfigured()).thenReturn(true);

    doThrow(ApiException.videoNotFound())
            .when(yt).fetchVideo(VIDEO_ID);

    mvc.perform(post("/api/youtube/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"url\":\"" + VIDEO_ID + "\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("VIDEO_NOT_FOUND"));

    doThrow(ApiException.quotaExceeded())
            .when(yt).fetchVideo(VIDEO_ID);

    mvc.perform(post("/api/youtube/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"url\":\"" + VIDEO_ID + "\"}"))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code").value("YOUTUBE_QUOTA_EXCEEDED"));
}

    // ---------- Demo ----------

    @Test
    void demo_isStoredAsDemoSource_withoutVideo_andIsIdempotent() throws Exception {
        stubBatchByKeyword();

        mvc.perform(post("/api/youtube/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("DEMO"))
                .andExpect(jsonPath("$.notice").value(containsString("не реальные комментарии YouTube")))
                .andExpect(jsonPath("$.comments[0].source").value("DEMO"))
                .andExpect(jsonPath("$.comments[0].videoId").doesNotExist());
        long first = commentRepository.count();
        assertThat(first).isGreaterThanOrEqualTo(10);

        mvc.perform(post("/api/youtube/demo")).andExpect(status().isOk());
        assertThat(commentRepository.count()).isEqualTo(first);   // повторный запуск не плодит дубликаты
        assertThat(videoRepository.count()).isZero();

        mvc.perform(get("/api/comments").param("source", "DEMO").param("size", "100"))
                .andExpect(jsonPath("$.totalElements").value((int) first));
    }

    @Test
    void demo_whenMlIsDown_returns503() throws Exception {
        when(ml.predictBatch(anyList())).thenThrow(ApiException.mlUnavailable("down", null));
        mvc.perform(post("/api/youtube/demo"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ML_SERVICE_UNAVAILABLE"));
        assertThat(commentRepository.count()).isZero();
    }

    // ---------- отчёты и CSV ----------

    @Test
    void reports_csvExport_containsAnalyzedComments() throws Exception {
        when(ml.predict("=SUM(1+1) you idiot")).thenReturn(pred(true, 0.9));
        analyze("=SUM(1+1) you idiot");

        String csv = mvc.perform(get("/api/reports").param("format", "csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(csv).contains("comment_id,source,video_title");
        assertThat(csv).contains("TEXT").contains("true").contains("0.9000");
        assertThat(csv).contains("'=SUM(1+1) you idiot");   // защита от formula injection
        mvc.perform(get("/api/reports").param("format", "xml")).andExpect(status().isBadRequest());
    }

    @Test
    void reports_json_hasTotalsAndSources() throws Exception {
        when(ml.predict("hello")).thenReturn(pred(false, 0.02));
        analyze("hello");
        mvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.total").value(1))
                .andExpect(jsonPath("$.sources[0].source").value("TEXT"))
                .andExpect(jsonPath("$.videos.length()").value(0));
    }

    // ---------- health ----------

    @Test
    void health_reportsDatabaseMlAndYoutubeState() throws Exception {
        when(ml.health()).thenReturn(new MlHealth("ok", "test-model", true, "cpu", List.of("toxicity"), List.of("en", "ru"), null));
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database.status").value("UP"))
                .andExpect(jsonPath("$.mlService.modelLoaded").value(true))
                .andExpect(jsonPath("$.mlService.modelName").value("test-model"))
                .andExpect(jsonPath("$.youtube.configured").value(false))
                .andExpect(jsonPath("$.config.youtubeMaxCommentsLimit").value(1000));
    }

    @Test
    void health_mlUnreachable_isDegraded_notDown() throws Exception {
        when(ml.health()).thenReturn(MlHealth.unreachable("refused"));
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEGRADED"))
                .andExpect(jsonPath("$.mlService.status").value("unreachable"));
    }
}
