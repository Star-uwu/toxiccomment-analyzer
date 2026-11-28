package com.toxiccomment.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.toxiccomment.dto.StatsDtos;
import com.toxiccomment.dto.StatsDtos.TimelinePoint;
import com.toxiccomment.repository.AnalysisResultRepository.TimePoint;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatsCalculatorTest {
    private static TimePoint tp(String iso, boolean toxic) {
        return new TimePoint() {
            public Instant getAnalyzedAt() { return Instant.parse(iso); }
            public Boolean getToxic() { return toxic; }
        };
    }

    @Test
    void timeline_groupsByDay_andFillsGapsWithZeros() {
        List<TimelinePoint> t = StatsCalculator.timeline(List.of(
                tp("2026-01-01T10:00:00Z", true), tp("2026-01-01T12:00:00Z", false), tp("2026-01-03T09:00:00Z", true)));

        assertThat(t).hasSize(3);
        assertThat(t.get(0).date()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(t.get(0).total()).isEqualTo(2);
        assertThat(t.get(0).toxicPercent()).isEqualTo(50.0);
        assertThat(t.get(1).total()).isZero();              // пропущенный день
        assertThat(t.get(1).toxicPercent()).isZero();
        assertThat(t.get(2).toxic()).isEqualTo(1);
    }

    @Test
    void timeline_emptyInput_givesEmptyChart_notFakeData() {
        assertThat(StatsCalculator.timeline(List.of())).isEmpty();
    }

    @Test
    void percent_handlesEmptyAndRounds() {
        assertThat(StatsDtos.percent(0, 0)).isZero();
        assertThat(StatsDtos.percent(1, 3)).isEqualTo(33.3);
        assertThat(StatsDtos.percent(3, 3)).isEqualTo(100.0);
    }
}
