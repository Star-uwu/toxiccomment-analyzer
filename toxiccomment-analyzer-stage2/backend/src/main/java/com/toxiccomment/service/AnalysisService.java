package com.toxiccomment.service;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.exception.ApiException;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlPrediction;
import org.springframework.stereotype.Service;

/** Анализ одиночного текста: ML → сохранение. Если ML недоступен, в БД ничего не пишется. */
@Service
public class AnalysisService {
    private final MlClient ml;
    private final AnalysisStorageService storage;

    public AnalysisService(MlClient ml, AnalysisStorageService storage) {
        this.ml = ml;
        this.storage = storage;
    }

    public CommentDto analyzeText(String text) {
        if (text == null || text.isBlank()) {
            throw ApiException.badRequest("EMPTY_TEXT", "Текст для анализа пуст");
        }
        String clean = text.strip();
        MlPrediction prediction = ml.predict(clean);
        return storage.saveText(clean, prediction);
    }
}
