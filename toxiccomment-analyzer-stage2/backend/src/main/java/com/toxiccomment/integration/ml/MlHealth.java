package com.toxiccomment.integration.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record MlHealth(
        String status,
        @JsonProperty("model_name") String modelName,
        @JsonProperty("model_loaded") boolean modelLoaded,
        String device,
        List<String> labels,
        @JsonProperty("declared_languages") List<String> declaredLanguages,
        String error) {

    public static MlHealth unreachable(String error) {
        return new MlHealth("unreachable", null, false, null, List.of(), List.of(), error);
    }
}
