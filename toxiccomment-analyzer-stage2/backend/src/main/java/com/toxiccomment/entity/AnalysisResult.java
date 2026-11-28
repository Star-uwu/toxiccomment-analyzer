package com.toxiccomment.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "analysis_results")
public class AnalysisResult {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comment_id", nullable = false, unique = true)
    private Comment comment;
    @Column(name = "is_toxic", nullable = false)
    private boolean toxic;
    @Column(nullable = false)
    private double score;
    @Column(nullable = false)
    private double confidence;
    @Column(name = "model_name", nullable = false, length = 200)
    private String modelName;
    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;
    @OneToMany(mappedBy = "result", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<AnalysisCategoryScore> categoryScores = new ArrayList<>();

    public Long getId() { return id; }
    public Comment getComment() { return comment; }
    public void setComment(Comment v) { this.comment = v; }
    public boolean isToxic() { return toxic; }
    public void setToxic(boolean v) { this.toxic = v; }
    public double getScore() { return score; }
    public void setScore(double v) { this.score = v; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double v) { this.confidence = v; }
    public String getModelName() { return modelName; }
    public void setModelName(String v) { this.modelName = v; }
    public Instant getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Instant v) { this.analyzedAt = v; }
    public List<AnalysisCategoryScore> getCategoryScores() { return categoryScores; }
}
