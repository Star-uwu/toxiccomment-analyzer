package com.toxiccomment.controller;

import com.toxiccomment.dto.AnalysisDtos.DemoResponse;
import com.toxiccomment.dto.AnalysisDtos.PageResponse;
import com.toxiccomment.dto.YouTubeDtos.VideoDto;
import com.toxiccomment.dto.YouTubeDtos.YouTubeAnalysisResponse;
import com.toxiccomment.dto.YouTubeDtos.YouTubeAnalyzeRequest;
import com.toxiccomment.service.DemoService;
import com.toxiccomment.service.VideoService;
import com.toxiccomment.service.YouTubeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/youtube")
@Tag(name = "YouTube")
public class YouTubeController {
    private final YouTubeService youTubeService;
    private final DemoService demoService;
    private final VideoService videoService;

    public YouTubeController(YouTubeService youTubeService, DemoService demoService, VideoService videoService) {
        this.youTubeService = youTubeService;
        this.demoService = demoService;
        this.videoService = videoService;
    }

    @Operation(summary = "Загрузить комментарии видео через YouTube Data API v3 и проанализировать",
            description = "400 — неверная ссылка; 403 — комментарии отключены; 404 — видео не найдено; "
                    + "429 — квота YouTube; 503 — нет ключа или ML недоступен.")
    @PostMapping("/analyze")
    public YouTubeAnalysisResponse analyze(@Valid @RequestBody YouTubeAnalyzeRequest request) {
        return youTubeService.analyze(request.url(), request.maxComments());
    }

    @Operation(summary = "Demo: подготовленные тексты через настоящий ML-сервис (не реальные комментарии YouTube)")
    @PostMapping("/demo")
    public DemoResponse demo() {
        return demoService.run();
    }

    @Operation(summary = "Список проанализированных видео со статистикой")
    @GetMapping("/videos")
    public PageResponse<VideoDto> videos(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return videoService.list(page, size);
    }

    @Operation(summary = "Видео и его статистика (комментарии — через GET /api/comments?videoId=)")
    @GetMapping("/videos/{id}")
    public VideoDto video(@PathVariable Long id) {
        return videoService.get(id);
    }
}
