package com.mytube.reaction;

import com.mytube.user.User;
import com.mytube.video.Video;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "video_reactions")
public class VideoReaction {

    public enum Type { LIKE, DISLIKE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "video_id", nullable = false)
    private Video video;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Type type;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected VideoReaction() {
    }

    public VideoReaction(Video video, User user, Type type) {
        this.video = video;
        this.user = user;
        this.type = type;
    }

    public Long getId() { return id; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
}
