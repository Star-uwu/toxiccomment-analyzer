package com.toxiccomment.service;

import com.toxiccomment.config.AppProperties;
import com.toxiccomment.dto.HealthDtos.*;
import com.toxiccomment.integration.ml.MlClient;
import com.toxiccomment.integration.ml.MlHealth;
import com.toxiccomment.integration.youtube.YouTubeClient;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class HealthService {
    private final JdbcTemplate jdbc;
    private final MlClient ml;
    private final YouTubeClient youtube;
    private final AppProperties props;

    public HealthService(JdbcTemplate jdbc, MlClient ml, YouTubeClient youtube, AppProperties props) {
        this.jdbc = jdbc;
        this.ml = ml;
        this.youtube = youtube;
        this.props = props;
    }

    public HealthDto check() {
        DatabaseHealth db;
        try {
            jdbc.queryForObject("select 1", Integer.class);
            db = new DatabaseHealth("UP", null);
        } catch (Exception e) {
            db = new DatabaseHealth("DOWN", e.getClass().getSimpleName());
        }
        MlHealth h = ml.health();
        MlHealthDto mlDto = new MlHealthDto(h.status(), h.modelName(), h.modelLoaded(), h.device(),
                h.labels() == null ? List.of() : h.labels(),
                h.declaredLanguages() == null ? List.of() : h.declaredLanguages(), h.error());

        String status = !"UP".equals(db.status()) ? "DOWN" : (h.modelLoaded() ? "UP" : "DEGRADED");
        return new HealthDto(status, Instant.now(), db, mlDto, new YouTubeHealth(youtube.isConfigured()),
                new ConfigInfo(props.ml().baseUrl(), props.youtube().defaultMaxComments(), props.youtube().maxCommentsLimit()));
    }
}
