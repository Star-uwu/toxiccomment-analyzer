package com.toxiccomment.service;

import com.toxiccomment.config.AppProperties;
import com.toxiccomment.dto.YouTubeDtos.YouTubeAnalysisResponse;
import com.toxiccomment.entity.CommentSource;
import com.toxiccomment.exception.ApiException;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlPrediction;
import com.toxiccomment.integration.youtube.RawComment;
import com.toxiccomment.integration.youtube.VideoMeta;
import com.toxiccomment.integration.youtube.YouTubeClient;
import com.toxiccomment.integration.youtube.YouTubeUrlParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Импорт комментариев YouTube: URL → ID → YouTube API → ML → БД.
 * Метод намеренно не транзакционный: долгие HTTP-вызовы не держат транзакцию БД.
 */
@Service
public class YouTubeService {
    private static final Logger log = LoggerFactory.getLogger(YouTubeService.class);

    private final YouTubeClient youtube;
    private final MlClient ml;
    private final AnalysisStorageService storage;
    private final VideoService videoService;
    private final AppProperties props;

    public YouTubeService(YouTubeClient youtube, MlClient ml, AnalysisStorageService storage,
                          VideoService videoService, AppProperties props) {
        this.youtube = youtube;
        this.ml = ml;
        this.storage = storage;
        this.videoService = videoService;
        this.props = props;
    }

    public YouTubeAnalysisResponse analyze(String url, Integer maxComments) {
        String videoId = YouTubeUrlParser.extractVideoId(url);   // 400 при неверной ссылке

        int limit = props.youtube().maxCommentsLimit();
        int max = maxComments == null ? props.youtube().defaultMaxComments() : maxComments;
        if (max < 1 || max > limit) {
            throw ApiException.badRequest("INVALID_MAX_COMMENTS", "Количество комментариев должно быть от 1 до " + limit);
        }
        if (!youtube.isConfigured()) throw ApiException.youtubeNotConfigured();

        VideoMeta meta = youtube.fetchVideo(videoId);
        List<RawComment> fetched = youtube.fetchComments(videoId, max);

        // дедупликация по id и отсев комментариев без анализируемого текста (например, одна ссылка)
        Map<String, RawComment> unique = new LinkedHashMap<>();
        int skipped = 0;
        for (RawComment c : fetched) {
            if (!TextUtils.isAnalyzable(c.text())) { skipped++; continue; }
            unique.putIfAbsent(c.externalId(), c);
        }
        List<RawComment> toAnalyze = new ArrayList<>(unique.values());
        log.info("YouTube {}: получено {}, к анализу {}, пропущено {}", videoId, fetched.size(), toAnalyze.size(), skipped);

        List<MlPrediction> predictions = toAnalyze.isEmpty() ? List.of()
                : ml.predictBatch(toAnalyze.stream().map(RawComment::text).toList());

        SaveOutcome outcome = storage.saveBatch(meta, CommentSource.YOUTUBE, toAnalyze, predictions);
        return new YouTubeAnalysisResponse(videoService.get(outcome.videoId()), fetched.size(),
                outcome.created(), outcome.updated(), skipped);
    }
}
