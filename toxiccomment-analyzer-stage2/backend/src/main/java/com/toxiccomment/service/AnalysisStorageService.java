package com.toxiccomment.service;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.entity.*;
import com.toxiccomment.integration.ml.MlPrediction;
import com.toxiccomment.integration.ml.MlPrediction.MlCategory;
import com.toxiccomment.integration.youtube.RawComment;
import com.toxiccomment.integration.youtube.VideoMeta;
import com.toxiccomment.mapper.CommentMapper;
import com.toxiccomment.repository.CommentRepository;
import com.toxiccomment.repository.ToxicityCategoryRepository;
import com.toxiccomment.repository.VideoRepository;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Сохранение комментариев и результатов анализа (вся запись в БД — здесь, в одной транзакции). */
@Service
public class AnalysisStorageService {
    private static final String MAIN_LABEL = "toxicity";

    private final CommentRepository comments;
    private final VideoRepository videos;
    private final ToxicityCategoryRepository categories;
    private final CommentMapper mapper;

    public AnalysisStorageService(CommentRepository comments, VideoRepository videos,
                                  ToxicityCategoryRepository categories, CommentMapper mapper) {
        this.comments = comments;
        this.videos = videos;
        this.categories = categories;
        this.mapper = mapper;
    }

    @Transactional
    public CommentDto saveText(String text, MlPrediction prediction) {
        Comment c = new Comment();
        c.setSource(CommentSource.TEXT);
        c.setText(TextUtils.truncate(text, 5000));
        c.setCreatedAt(Instant.now());
        applyResult(c, prediction, new HashMap<>());
        comments.save(c);
        return mapper.toDto(c.getAnalysisResult());
    }

    /**
     * Сохраняет пакет комментариев. Дубликатов нет: комментарий уникален по (source, externalId);
     * при повторном импорте существующие обновляются.
     */
    @Transactional
    public SaveOutcome saveBatch(VideoMeta meta, CommentSource source, List<RawComment> raws, List<MlPrediction> predictions) {
        if (raws.size() != predictions.size()) {
            throw new IllegalArgumentException("Число комментариев и результатов анализа не совпадает");
        }
        Video video = meta == null ? null : upsertVideo(meta);

        Map<String, Comment> existing = new HashMap<>();
        List<String> ids = raws.stream().map(RawComment::externalId).toList();
        if (!ids.isEmpty()) {
            for (Comment c : comments.findBySourceAndExternalIdIn(source, ids)) existing.put(c.getExternalId(), c);
        }

        int created = 0, updated = 0;
        List<CommentDto> dtos = new ArrayList<>(raws.size());
        Map<String, ToxicityCategory> cache = new HashMap<>();
        Instant now = Instant.now();
        for (int i = 0; i < raws.size(); i++) {
            RawComment raw = raws.get(i);
            Comment c = existing.get(raw.externalId());
            if (c == null) {
                c = new Comment();
                c.setSource(source);
                c.setExternalId(raw.externalId());
                c.setCreatedAt(now);
                created++;
            } else {
                updated++;
            }
            c.setText(TextUtils.truncate(raw.text(), 5000));
            c.setAuthorName(TextUtils.truncate(raw.authorName(), 300));
            c.setPublishedAt(raw.publishedAt());
            c.setVideo(video);
            applyResult(c, predictions.get(i), cache);
            comments.save(c);
            dtos.add(mapper.toDto(c.getAnalysisResult()));
        }
        return new SaveOutcome(created, updated, video == null ? null : video.getId(), dtos);
    }

    private Video upsertVideo(VideoMeta meta) {
        Video v = videos.findByYoutubeVideoId(meta.videoId()).orElseGet(Video::new);
        v.setYoutubeVideoId(meta.videoId());
        v.setTitle(TextUtils.truncate(meta.title(), 500));
        v.setChannelTitle(TextUtils.truncate(meta.channelTitle(), 300));
        v.setUrl(meta.url());
        v.setAnalyzedAt(Instant.now());
        return videos.save(v);
    }

    private void applyResult(Comment c, MlPrediction p, Map<String, ToxicityCategory> cache) {
        AnalysisResult r = c.getAnalysisResult();
        if (r == null) {
            r = new AnalysisResult();
            r.setComment(c);
            c.setAnalysisResult(r);
        }
        r.setToxic(p.toxic());
        r.setScore(p.score());
        r.setConfidence(p.confidence());
        r.setModelName(p.modelName());
        r.setAnalyzedAt(Instant.now());

        // Категории — только реально обнаруженные моделью (кроме основной метки toxicity).
        Map<String, AnalysisCategoryScore> current = r.getCategoryScores().stream()
                .collect(Collectors.toMap(s -> s.getCategory().getCode(), s -> s));
        Set<String> keep = new HashSet<>();
        for (MlCategory mc : p.safeCategories()) {
            if (MAIN_LABEL.equals(mc.key()) || !mc.detected()) continue;
            keep.add(mc.key());
            AnalysisCategoryScore s = current.get(mc.key());
            if (s == null) {
                s = new AnalysisCategoryScore();
                s.setResult(r);
                s.setCategory(cache.computeIfAbsent(mc.key(), k -> findOrCreateCategory(mc)));
                r.getCategoryScores().add(s);
            }
            s.setScore(mc.score());
        }
        r.getCategoryScores().removeIf(s -> !keep.contains(s.getCategory().getCode()));
    }

    private ToxicityCategory findOrCreateCategory(MlCategory mc) {
        return categories.findByCode(mc.key()).orElseGet(() -> {
            ToxicityCategory cat = new ToxicityCategory();
            cat.setCode(mc.key());
            cat.setName(mc.name() != null ? mc.name() : mc.key());
            cat.setDescription(TextUtils.truncate(mc.description(), 300));
            return categories.save(cat);
        });
    }
}
