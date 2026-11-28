package com.toxiccomment.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.toxiccomment.dto.AnalysisDtos.DemoResponse;
import com.toxiccomment.entity.CommentSource;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlPrediction;
import com.toxiccomment.integration.youtube.RawComment;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * Demo-режим: заранее подготовленные тексты проходят через НАСТОЯЩИЙ ML-сервис.
 * Они сохраняются с source=DEMO, без видео, и никогда не выдаются за комментарии YouTube.
 */
@Service
public class DemoService {
    public record DemoSample(String author, String text) {}

    private final MlClient ml;
    private final AnalysisStorageService storage;
    private final ObjectMapper mapper;

    public DemoService(MlClient ml, AnalysisStorageService storage, ObjectMapper mapper) {
        this.ml = ml;
        this.storage = storage;
        this.mapper = mapper;
    }

    public DemoResponse run() {
        List<DemoSample> samples = loadSamples();
        List<RawComment> raws = new ArrayList<>();
        for (int i = 0; i < samples.size(); i++) {
            raws.add(new RawComment("demo-" + (i + 1), samples.get(i).text(), samples.get(i).author(), null));
        }
        List<MlPrediction> predictions = ml.predictBatch(raws.stream().map(RawComment::text).toList());
        SaveOutcome outcome = storage.saveBatch(null, CommentSource.DEMO, raws, predictions);
        long toxic = predictions.stream().filter(MlPrediction::toxic).count();
        return new DemoResponse("DEMO",
                "Это демонстрационные тексты, а не реальные комментарии YouTube. Оценки получены настоящей ML-моделью.",
                raws.size(), toxic, outcome.comments());
    }

    private List<DemoSample> loadSamples() {
        try (InputStream in = new ClassPathResource("demo-comments.json").getInputStream()) {
            return mapper.readValue(in, new TypeReference<List<DemoSample>>() {});
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать demo-comments.json", e);
        }
    }
}
