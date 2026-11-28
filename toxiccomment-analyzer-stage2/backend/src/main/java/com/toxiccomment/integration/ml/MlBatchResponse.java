package com.toxiccomment.integration.ml;

import java.util.List;

public record MlBatchResponse(List<MlPrediction> results) {}
