package com.toxiccomment.service;

import static com.toxiccomment.dto.StatsDtos.percent;

import com.toxiccomment.dto.AnalysisDtos.PageResponse;
import com.toxiccomment.dto.YouTubeDtos.VideoDto;
import com.toxiccomment.entity.Video;
import com.toxiccomment.exception.ApiException;
import com.toxiccomment.repository.AnalysisResultRepository;
import com.toxiccomment.repository.AnalysisResultRepository.VideoStatsRow;
import com.toxiccomment.repository.VideoRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VideoService {
    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "analyzedAt", "id");

    private final VideoRepository videos;
    private final AnalysisResultRepository results;

    public VideoService(VideoRepository videos, AnalysisResultRepository results) {
        this.videos = videos;
        this.results = results;
    }

    @Transactional(readOnly = true)
    public PageResponse<VideoDto> list(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw ApiException.badRequest("INVALID_PAGING", "page >= 0, size от 1 до 100");
        }
        Page<Video> p = videos.findAll(PageRequest.of(page, size, NEWEST));
        return new PageResponse<>(toDtos(p.getContent()), page, size, p.getTotalElements(), p.getTotalPages());
    }

    @Transactional(readOnly = true)
    public VideoDto get(Long id) {
        Video v = videos.findById(id).orElseThrow(() -> ApiException.notFound("VIDEO_NOT_FOUND", "Видео с id " + id + " не найдено"));
        return toDtos(List.of(v)).get(0);
    }

    @Transactional(readOnly = true)
    public List<VideoDto> recent(int n) {
        return toDtos(videos.findAll(PageRequest.of(0, n, NEWEST)).getContent());
    }

    /** Сравнение видео: последние n, по убыванию процента токсичности. */
    @Transactional(readOnly = true)
    public List<VideoDto> comparison(int n) {
        return recent(n).stream()
                .sorted(Comparator.comparingDouble(VideoDto::toxicPercent).reversed())
                .toList();
    }

    private List<VideoDto> toDtos(List<Video> list) {
        if (list.isEmpty()) return List.of();
        Map<Long, VideoStatsRow> stats = results.videoStats(list.stream().map(Video::getId).toList()).stream()
                .collect(Collectors.toMap(VideoStatsRow::getVideoId, Function.identity()));
        return list.stream().map(v -> {
            VideoStatsRow s = stats.get(v.getId());
            long total = s == null ? 0 : s.getTotal();
            long toxic = s == null ? 0 : s.getToxic();
            return new VideoDto(v.getId(), v.getYoutubeVideoId(), v.getTitle(), v.getChannelTitle(), v.getUrl(),
                    v.getAnalyzedAt(), total, toxic, total - toxic, percent(toxic, total));
        }).toList();
    }
}
