package com.toxiccomment.service;

import static com.toxiccomment.dto.StatsDtos.percent;

import com.toxiccomment.dto.StatsDtos.TimelinePoint;
import com.toxiccomment.repository.AnalysisResultRepository.TimePoint;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

public final class StatsCalculator {
    private StatsCalculator() {}

    /** Группировка по дням (UTC) с заполнением пропущенных дней нулями. Пустой вход → пустой график. */
    public static List<TimelinePoint> timeline(List<TimePoint> points) {
        if (points.isEmpty()) return List.of();
        TreeMap<LocalDate, long[]> byDay = new TreeMap<>();
        for (TimePoint p : points) {
            LocalDate d = p.getAnalyzedAt().atZone(ZoneOffset.UTC).toLocalDate();
            long[] a = byDay.computeIfAbsent(d, k -> new long[2]);
            a[0]++;
            if (Boolean.TRUE.equals(p.getToxic())) a[1]++;
        }
        LocalDate first = byDay.firstKey();
        LocalDate last = byDay.lastKey();
        List<TimelinePoint> out = new ArrayList<>();
        for (LocalDate d = first; !d.isAfter(last); d = d.plusDays(1)) {
            long[] a = byDay.getOrDefault(d, new long[2]);
            out.add(new TimelinePoint(d, a[0], a[1], a[0] - a[1], percent(a[1], a[0])));
        }
        return out;
    }
}
