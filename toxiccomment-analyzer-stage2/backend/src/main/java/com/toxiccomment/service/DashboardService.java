package com.toxiccomment.service;

import com.toxiccomment.dto.StatsDtos.*;
import com.toxiccomment.mapper.CommentMapper;
import com.toxiccomment.repository.AnalysisResultRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final AnalysisResultRepository results;
    private final VideoService videoService;
    private final CommentMapper mapper;

    public DashboardService(AnalysisResultRepository results, VideoService videoService, CommentMapper mapper) {
        this.results = results;
        this.videoService = videoService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public DashboardDto statistics(LocalDate from, LocalDate to) {
        DateRange r = DateRange.of(from, to);
        long total = results.countBetween(r.from(), r.to());
        long toxic = results.countToxicBetween(r.from(), r.to());

        return new DashboardDto(
                Totals.of(total, toxic),
                StatsCalculator.timeline(results.findTimePoints(r.from(), r.to())),
                List.of(new DistributionItem("Toxic", toxic), new DistributionItem("Non-toxic", total - toxic)),
                results.categoryCounts(r.from(), r.to()).stream()
                        .map(c -> new CategoryStat(c.getCode(), c.getName(), c.getCnt())).toList(),
                results.findRecentToxic(r.from(), r.to(), PageRequest.of(0, 8)).stream().map(mapper::toDto).toList(),
                videoService.recent(5));
    }
}
