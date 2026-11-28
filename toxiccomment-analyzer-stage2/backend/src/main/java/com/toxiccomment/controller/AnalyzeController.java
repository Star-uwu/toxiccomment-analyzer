package com.toxiccomment.controller;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.dto.AnalysisDtos.TextAnalyzeRequest;
import com.toxiccomment.service.AnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analyze")
@Tag(name = "Text analysis")
public class AnalyzeController {
    private final AnalysisService service;

    public AnalyzeController(AnalysisService service) { this.service = service; }

    @Operation(summary = "Анализ текста на токсичность (ML-модель) с сохранением результата",
            description = "400 — пустой/некорректный текст; 503 — ML-сервис недоступен.")
    @PostMapping("/text")
    public CommentDto analyzeText(@Valid @RequestBody TextAnalyzeRequest request) {
        return service.analyzeText(request.text());
    }
}
