package com.mytube.comment;

import com.mytube.common.ApiException;
import com.mytube.common.PageResponse;
import com.mytube.dto.Dtos.CommentDto;
import com.mytube.security.AuthUser;
import com.mytube.user.UserRepository;
import com.mytube.video.Video;
import com.mytube.video.VideoService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {

    private final CommentRepository comments;
    private final UserRepository users;
    private final VideoService videoService;

    public CommentService(CommentRepository comments, UserRepository users, VideoService videoService) {
        this.comments = comments;
        this.users = users;
        this.videoService = videoService;
    }

    @Transactional(readOnly = true)
    public PageResponse<CommentDto> list(Long videoId, AuthUser me, int page, int size) {
        videoService.getWatchable(videoId, me);
        var p = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.of(comments.findByVideoId(videoId, p), CommentDto::of);
    }

    @Transactional
    public CommentDto add(Long videoId, AuthUser me, String content) {
        if (me == null) throw ApiException.unauthorized();
        Video video = videoService.getWatchable(videoId, me);
        var user = users.findById(me.id()).orElseThrow(ApiException::unauthorized);
        return CommentDto.of(comments.save(new Comment(video, user, content.trim())));
    }

    /** The comment author or the video owner can delete a comment. */
    @Transactional
    public void delete(Long commentId, AuthUser me) {
        if (me == null) throw ApiException.unauthorized();
        Comment c = comments.findById(commentId).orElseThrow(() -> ApiException.notFound("Comment"));
        boolean author = c.getUser().getId().equals(me.id());
        boolean videoOwner = c.getVideo().getOwner().getId().equals(me.id());
        if (!author && !videoOwner) throw ApiException.forbidden();
        comments.delete(c);
    }
}
