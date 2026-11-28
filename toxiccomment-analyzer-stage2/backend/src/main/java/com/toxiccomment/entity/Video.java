package com.toxiccomment.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "videos")
public class Video {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "youtube_video_id", nullable = false, unique = true, length = 32)
    private String youtubeVideoId;
    @Column(nullable = false, length = 500)
    private String title;
    @Column(name = "channel_title", length = 300)
    private String channelTitle;
    @Column(nullable = false, length = 500)
    private String url;
    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    public Long getId() { return id; }
    public String getYoutubeVideoId() { return youtubeVideoId; }
    public void setYoutubeVideoId(String v) { this.youtubeVideoId = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getChannelTitle() { return channelTitle; }
    public void setChannelTitle(String v) { this.channelTitle = v; }
    public String getUrl() { return url; }
    public void setUrl(String v) { this.url = v; }
    public Instant getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Instant v) { this.analyzedAt = v; }
}
