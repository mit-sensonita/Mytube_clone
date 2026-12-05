package com.mytube.dto;

import java.time.Instant;

import com.mytube.comment.Comment;
import com.mytube.user.User;
import com.mytube.video.Video;
import com.mytube.video.Visibility;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** All request / response objects in one place (Java records = immutable DTOs). */
public final class Dtos {

    private Dtos() {
    }

    // ---------- Auth ----------

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50)
            @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "only letters, numbers and _")
            String username,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 6, max = 72) String password,
            @Size(max = 100) String channelName) {
    }

    public record LoginRequest(
            @NotBlank String login,      // username or email
            @NotBlank String password) {
    }

    public record AuthResponse(String token, UserDto user) {
    }

    // ---------- Users / channels ----------

    public record UserDto(Long id, String username, String channelName) {
        public static UserDto of(User u) {
            return new UserDto(u.getId(), u.getUsername(), u.getChannelName());
        }
    }

    public record ChannelDto(Long id, String username, String channelName, String description,
                             long subscriberCount, long videoCount, boolean subscribed,
                             boolean mine, Instant createdAt) {
    }

    public record UpdateChannelRequest(
            @NotBlank @Size(max = 100) String channelName,
            @Size(max = 1000) String description) {
    }

    // ---------- Videos ----------

    public record VideoSummary(Long id, String title, String thumbnailUrl, UserDto channel,
                               long viewCount, Visibility visibility, Instant createdAt) {
        public static VideoSummary of(Video v) {
            return new VideoSummary(v.getId(), v.getTitle(), Dtos.thumbnailUrl(v), UserDto.of(v.getOwner()),
                    v.getViewCount(), v.getVisibility(), v.getCreatedAt());
        }
    }

    public record VideoDetail(Long id, String title, String description, String streamUrl,
                              String thumbnailUrl, UserDto channel, long subscriberCount,
                              boolean subscribed, boolean mine, long viewCount, long likeCount,
                              long dislikeCount, String myReaction, long commentCount,
                              Visibility visibility, Instant createdAt) {
    }

    public record UpdateVideoRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 5000) String description,
            Visibility visibility) {
    }

    /** type = LIKE, DISLIKE or NONE (remove my reaction). */
    public record ReactionRequest(@NotBlank @Pattern(regexp = "LIKE|DISLIKE|NONE") String type) {
    }

    public record ReactionResponse(long likeCount, long dislikeCount, String myReaction) {
    }

    // ---------- Comments ----------

    public record CommentRequest(@NotBlank @Size(max = 2000) String content) {
    }

    public record CommentDto(Long id, String content, UserDto user, Instant createdAt) {
        public static CommentDto of(Comment c) {
            return new CommentDto(c.getId(), c.getContent(), UserDto.of(c.getUser()), c.getCreatedAt());
        }
    }

    public static String thumbnailUrl(Video v) {
        return v.getThumbnailFile() == null ? null : "/api/videos/" + v.getId() + "/thumbnail";
    }
}
