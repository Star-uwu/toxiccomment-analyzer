package com.toxiccomment.dto;

import com.toxiccomment.dto.AnalysisDtos.CommentDto;
import com.toxiccomment.dto.YouTubeDtos.VideoDto;
import com.toxiccomment.entity.CommentSource;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class StatsDtos {
    private StatsDtos() {}

    public record Totals(long total, long toxic, long safe, double toxicPercent) {
        public static Totals of(long total, long toxic) {
            return new Totals(total, toxic, total - toxic, percent(toxic, total));
        }
    }

    public record TimelinePoint(LocalDate date, long total, long toxic, long safe, double toxicPercent) {}
    public record DistributionItem(String label, long count) {}
    public record CategoryStat(String code, String name, long count) {}
    public record SourceStat(CommentSource source, long total, long toxic, double toxicPercent) {}

    public record DashboardDto(Totals totals, List<TimelinePoint> timeline, List<DistributionItem> distribution,
                               List<CategoryStat> categories, List<CommentDto> recentToxic, List<VideoDto> recentVideos) {}

    public record ReportDto(Instant generatedAt, LocalDate from, LocalDate to, Totals totals,
                            List<TimelinePoint> timeline, List<CategoryStat> categories,
                            List<SourceStat> sources, List<VideoDto> videos) {}

    /** Процент с точностью до 0.1; 0 при пустой выборке (без NaN). */
    public static double percent(long part, long total) {
        if (total <= 0) return 0.0;
        return Math.round(part * 1000.0 / total) / 10.0;
    }
}
