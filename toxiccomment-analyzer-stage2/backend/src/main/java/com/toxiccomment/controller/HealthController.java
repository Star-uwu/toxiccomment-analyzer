package com.toxiccomment.controller;

import com.toxiccomment.dto.HealthDtos.HealthDto;
import com.toxiccomment.service.HealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
@Tag(name = "Health")
public class HealthController {
    private final HealthService service;

    public HealthController(HealthService service) { this.service = service; }

    @Operation(summary = "Состояние backend, БД, ML-сервиса и наличие YouTube-ключа",
            description = "UP / DEGRADED (ML не готов) → HTTP 200; DOWN (БД недоступна) → HTTP 503.")
    @GetMapping
    public ResponseEntity<HealthDto> health() {
        HealthDto h = service.check();
        return ResponseEntity.status("DOWN".equals(h.status()) ? 503 : 200).body(h);
    }
}
