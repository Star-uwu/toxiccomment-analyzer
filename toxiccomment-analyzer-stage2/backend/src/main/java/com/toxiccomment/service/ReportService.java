package com.toxiccomment.service;

import static com.toxiccomment.dto.StatsDtos.percent;

import com.toxiccomment.dto.StatsDtos.*;
import com.toxiccomment.entity.AnalysisResult;
import com.toxiccomment.repository.AnalysisResultRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {
    private static final int CSV_LIMIT = 50_000;

    private final AnalysisResultRepository results;
    private final VideoService videoService;

    public ReportService(AnalysisResultRepository results, VideoService videoService) {
        this.results = results;
        this.videoService = videoService;
    }

    @Transactional(readOnly = true)
    public ReportDto report(LocalDate from, LocalDate to) {
        DateRange r = DateRange.of(from, to);
        long total = results.countBetween(r.from(), r.to());
        long toxic = results.countToxicBetween(r.from(), r.to());
        return new ReportDto(Instant.now(), from, to, Totals.of(total, toxic),
                StatsCalculator.timeline(results.findTimePoints(r.from(), r.to())),
                results.categoryCounts(r.from(), r.to()).stream()
                        .map(c -> new CategoryStat(c.getCode(), c.getName(), c.getCnt())).toList(),
                results.sourceStats(r.from(), r.to()).stream()
                        .map(s -> new SourceStat(s.getSource(), s.getTotal(), s.getToxic(), percent(s.getToxic(), s.getTotal())))
                        .toList(),
                videoService.comparison(20));   // сравнение видео — за всё время
    }

    /** CSV со всеми результатами анализа за период (не более 50 000 строк). */
    @Transactional(readOnly = true)
    public byte[] exportCsv(LocalDate from, LocalDate to) {
        DateRange r = DateRange.of(from, to);
        Specification<AnalysisResult> inRange = (root, q, cb) -> cb.and(
                cb.greaterThanOrEqualTo(root.<Instant>get("analyzedAt"), r.from()),
                cb.lessThan(root.<Instant>get("analyzedAt"), r.to()));
        List<AnalysisResult> rows = results.findAll(inRange,
                PageRequest.of(0, CSV_LIMIT, Sort.by(Sort.Direction.ASC, "analyzedAt", "id"))).getContent();

        CsvWriter csv = new CsvWriter();
        csv.row(List.of("comment_id", "source", "video_title", "author", "published_at", "analyzed_at",
                "is_toxic", "toxicity_score", "model", "text"));
        for (AnalysisResult a : rows) {
            var c = a.getComment();
            csv.row(List.of(
                    String.valueOf(c.getId()), c.getSource().name(),
                    CsvWriter.text(c.getVideo() == null ? "" : c.getVideo().getTitle()),
                    CsvWriter.text(c.getAuthorName()),
                    c.getPublishedAt() == null ? "" : c.getPublishedAt().toString(),
                    a.getAnalyzedAt().toString(),
                    String.valueOf(a.isToxic()), String.format(java.util.Locale.ROOT, "%.4f", a.getScore()),
                    CsvWriter.text(a.getModelName()), CsvWriter.text(c.getText())));
        }
        return csv.toBytes();
    }
}
