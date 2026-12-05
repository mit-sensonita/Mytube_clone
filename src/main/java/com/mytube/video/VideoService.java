package com.mytube.video;

import com.mytube.comment.CommentRepository;
import com.mytube.common.ApiException;
import com.mytube.common.PageResponse;
import com.mytube.dto.Dtos;
import com.mytube.dto.Dtos.*;
import com.mytube.reaction.VideoReaction;
import com.mytube.reaction.VideoReactionRepository;
import com.mytube.security.AuthUser;
import com.mytube.storage.StorageService;
import com.mytube.storage.StorageService.Folder;
import com.mytube.subscription.SubscriptionRepository;
import com.mytube.user.User;
import com.mytube.user.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;

@Service
public class VideoService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt");

    private final VideoRepository videos;
    private final UserRepository users;
    private final VideoReactionRepository reactions;
    private final CommentRepository comments;
    private final SubscriptionRepository subscriptions;
    private final StorageService storage;

    public VideoService(VideoRepository videos, UserRepository users, VideoReactionRepository reactions,
                        CommentRepository comments, SubscriptionRepository subscriptions,
                        StorageService storage) {
        this.videos = videos;
        this.users = users;
        this.reactions = reactions;
        this.comments = comments;
        this.subscriptions = subscriptions;
        this.storage = storage;
    }

    // ---------------- Feeds ----------------

    @Transactional(readOnly = true)
    public PageResponse<VideoSummary> latest(int page, int size) {
        return PageResponse.of(videos.findByVisibility(Visibility.PUBLIC, PageRequest.of(page, size, NEWEST)),
                VideoSummary::of);
    }

    @Transactional(readOnly = true)
    public PageResponse<VideoSummary> trending(int page, int size) {
        Pageable p = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "viewCount").and(NEWEST));
        return PageResponse.of(videos.findByVisibility(Visibility.PUBLIC, p), VideoSummary::of);
    }

    @Transactional(readOnly = true)
    public PageResponse<VideoSummary> search(String q, int page, int size) {
        if (!StringUtils.hasText(q)) return latest(page, size);
        return PageResponse.of(videos.search(q.trim(), PageRequest.of(page, size, NEWEST)), VideoSummary::of);
    }

    @Transactional(readOnly = true)
    public PageResponse<VideoSummary> subscriptionFeed(AuthUser me, int page, int size) {
        requireUser(me);
        List<Long> channelIds = subscriptions.findChannelIdsBySubscriberId(me.id());
        if (channelIds.isEmpty()) {
            return new PageResponse<>(List.of(), page, size, 0, 0);
        }
        return PageResponse.of(videos.findByOwnerIdInAndVisibility(channelIds, Visibility.PUBLIC,
                PageRequest.of(page, size, NEWEST)), VideoSummary::of);
    }

    // ---------------- Single video ----------------

    /** Loads a video and checks the viewer is allowed to see it. */
    @Transactional(readOnly = true)
    public Video getWatchable(Long id, AuthUser me) {
        Video v = videos.findById(id).orElseThrow(() -> ApiException.notFound("Video"));
        if (v.getVisibility() == Visibility.PRIVATE && !isOwner(v, me)) {
            throw ApiException.notFound("Video");   // hide that it exists
        }
        return v;
    }

    /** Video page data. Each call counts as one view. */
    @Transactional
    public VideoDetail watch(Long id, AuthUser me) {
        Video v = getWatchable(id, me);
        videos.incrementViews(id);

        User owner = v.getOwner();
        String myReaction = me == null ? null : reactions.findByVideoIdAndUserId(id, me.id())
                .map(r -> r.getType().name()).orElse(null);
        boolean subscribed = me != null && subscriptions.existsBySubscriberIdAndChannelId(me.id(), owner.getId());

        return new VideoDetail(
                v.getId(), v.getTitle(), v.getDescription(),
                "/api/videos/" + v.getId() + "/stream",
                Dtos.thumbnailUrl(v),
                UserDto.of(owner),
                subscriptions.countByChannelId(owner.getId()),
                subscribed,
                isOwner(v, me),
                v.getViewCount() + 1,
                reactions.countByVideoIdAndType(id, VideoReaction.Type.LIKE),
                reactions.countByVideoIdAndType(id, VideoReaction.Type.DISLIKE),
                myReaction,
                comments.countByVideoId(id),
                v.getVisibility(),
                v.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public StreamFile streamFile(Long id, AuthUser me) {
        Video v = getWatchable(id, me);
        return new StreamFile(storage.load(v.getVideoFile(), Folder.VIDEOS), v.getContentType());
    }

    @Transactional(readOnly = true)
    public Resource thumbnail(Long id, AuthUser me) {
        Video v = getWatchable(id, me);
        if (v.getThumbnailFile() == null) throw ApiException.notFound("Thumbnail");
        return storage.load(v.getThumbnailFile(), Folder.THUMBNAILS);
    }

    public record StreamFile(Resource resource, String contentType) {
    }

    // ---------------- Create / update / delete ----------------

    @Transactional
    public VideoSummary upload(AuthUser me, MultipartFile file, MultipartFile thumbnail,
                               String title, String description, Visibility visibility) {
        requireUser(me);
        if (file == null || file.isEmpty()) throw ApiException.badRequest("Please choose a video file");
        String type = Objects.requireNonNullElse(file.getContentType(), "");
        if (!type.startsWith("video/")) throw ApiException.badRequest("File must be a video");
        if (!StringUtils.hasText(title) || title.length() > 200) {
            throw ApiException.badRequest("Title is required (max 200 characters)");
        }
        if (thumbnail != null && !thumbnail.isEmpty()
                && !Objects.requireNonNullElse(thumbnail.getContentType(), "").startsWith("image/")) {
            throw ApiException.badRequest("Thumbnail must be an image");
        }

        User owner = users.findById(me.id()).orElseThrow(ApiException::unauthorized);
        String videoName = storage.store(file, Folder.VIDEOS);
        String thumbName = (thumbnail != null && !thumbnail.isEmpty())
                ? storage.store(thumbnail, Folder.THUMBNAILS) : null;

        Video v = videos.save(new Video(owner, title.trim(), description, videoName, type, thumbName,
                visibility == null ? Visibility.PUBLIC : visibility));
        return VideoSummary.of(v);
    }

    @Transactional
    public VideoSummary update(Long id, AuthUser me, UpdateVideoRequest req) {
        Video v = ownedVideo(id, me);
        v.setTitle(req.title().trim());
        v.setDescription(req.description());
        if (req.visibility() != null) v.setVisibility(req.visibility());
        return VideoSummary.of(v);
    }

    @Transactional
    public void delete(Long id, AuthUser me) {
        Video v = ownedVideo(id, me);
        videos.delete(v);   // comments / reactions go with it (ON DELETE CASCADE)
        storage.delete(v.getVideoFile(), Folder.VIDEOS);
        storage.delete(v.getThumbnailFile(), Folder.THUMBNAILS);
    }

    // ---------------- Likes / dislikes ----------------

    @Transactional
    public ReactionResponse react(Long id, AuthUser me, String type) {
        requireUser(me);
        Video v = getWatchable(id, me);
        var existing = reactions.findByVideoIdAndUserId(id, me.id());

        if ("NONE".equals(type)) {
            existing.ifPresent(reactions::delete);
        } else {
            VideoReaction.Type t = VideoReaction.Type.valueOf(type);
            if (existing.isPresent()) {
                existing.get().setType(t);
            } else {
                reactions.save(new VideoReaction(v, users.getReferenceById(me.id()), t));
            }
        }
        reactions.flush();
        return new ReactionResponse(
                reactions.countByVideoIdAndType(id, VideoReaction.Type.LIKE),
                reactions.countByVideoIdAndType(id, VideoReaction.Type.DISLIKE),
                "NONE".equals(type) ? null : type);
    }

    // ---------------- helpers ----------------

    private Video ownedVideo(Long id, AuthUser me) {
        requireUser(me);
        Video v = videos.findById(id).orElseThrow(() -> ApiException.notFound("Video"));
        if (!isOwner(v, me)) throw ApiException.forbidden();
        return v;
    }

    private static boolean isOwner(Video v, AuthUser me) {
        return me != null && v.getOwner().getId().equals(me.id());
    }

    private static void requireUser(AuthUser me) {
        if (me == null) throw ApiException.unauthorized();
    }
}
