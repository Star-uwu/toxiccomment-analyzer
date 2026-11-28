package com.toxiccomment.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "comments")
public class Comment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "external_id", length = 100)
    private String externalId;
    @Column(name = "content", nullable = false, length = 5000)
    private String text;
    @Column(name = "author_name", length = 300)
    private String authorName;
    @Column(name = "published_at")
    private Instant publishedAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CommentSource source;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "video_id")
    private Video video;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @OneToOne(mappedBy = "comment", cascade = CascadeType.ALL, orphanRemoval = true)
    private AnalysisResult analysisResult;

    public Long getId() { return id; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String v) { this.externalId = v; }
    public String getText() { return text; }
    public void setText(String v) { this.text = v; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String v) { this.authorName = v; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant v) { this.publishedAt = v; }
    public CommentSource getSource() { return source; }
    public void setSource(CommentSource v) { this.source = v; }
    public Video getVideo() { return video; }
    public void setVideo(Video v) { this.video = v; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant v) { this.createdAt = v; }
    public AnalysisResult getAnalysisResult() { return analysisResult; }
    public void setAnalysisResult(AnalysisResult v) { this.analysisResult = v; }
}
