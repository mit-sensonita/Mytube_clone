package com.mytube.video;

import com.mytube.user.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "videos")
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 200)
    private String title;

    @Lob
    @Column(name = "description")
    private String description;

    @Column(name = "video_file", nullable = false)
    private String videoFile;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "thumbnail_file")
    private String thumbnailFile;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Visibility visibility = Visibility.PUBLIC;

    @Column(name = "view_count", nullable = false)
    private long viewCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Video() {
    }

    public Video(User owner, String title, String description, String videoFile,
                 String contentType, String thumbnailFile, Visibility visibility) {
        this.owner = owner;
        this.title = title;
        this.description = description;
        this.videoFile = videoFile;
        this.contentType = contentType;
        this.thumbnailFile = thumbnailFile;
        this.visibility = visibility;
    }

    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getVideoFile() { return videoFile; }
    public String getContentType() { return contentType; }
    public String getThumbnailFile() { return thumbnailFile; }
    public void setThumbnailFile(String thumbnailFile) { this.thumbnailFile = thumbnailFile; }
    public Visibility getVisibility() { return visibility; }
    public void setVisibility(Visibility visibility) { this.visibility = visibility; }
    public long getViewCount() { return viewCount; }
    public Instant getCreatedAt() { return createdAt; }
}
