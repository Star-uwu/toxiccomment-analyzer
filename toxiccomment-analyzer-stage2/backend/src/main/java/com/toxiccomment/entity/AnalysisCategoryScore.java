package com.toxiccomment.entity;

import jakarta.persistence.*;

/** Связь AnalysisResult N—M ToxicityCategory с оценкой модели по категории. */
@Entity
@Table(name = "analysis_category_scores")
public class AnalysisCategoryScore {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_result_id", nullable = false)
    private AnalysisResult result;
    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ToxicityCategory category;
    @Column(nullable = false)
    private double score;

    public Long getId() { return id; }
    public AnalysisResult getResult() { return result; }
    public void setResult(AnalysisResult v) { this.result = v; }
    public ToxicityCategory getCategory() { return category; }
    public void setCategory(ToxicityCategory v) { this.category = v; }
    public double getScore() { return score; }
    public void setScore(double v) { this.score = v; }
}
