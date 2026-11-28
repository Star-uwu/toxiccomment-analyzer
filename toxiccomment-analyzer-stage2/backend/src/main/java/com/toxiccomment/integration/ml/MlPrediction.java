package com.toxiccomment.integration.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Ответ ML-сервиса /predict (формат snake_case). */
public record MlPrediction(
        @JsonProperty("is_toxic") boolean toxic,
        double score,
        double confidence,
        List<MlCategory> categories,
        @JsonProperty("model_name") String modelName) {

    public record MlCategory(String key, String name, String description, double score, boolean detected) {}

    public List<MlCategory> safeCategories() {
        return categories == null ? List.of() : categories;
    }
}
