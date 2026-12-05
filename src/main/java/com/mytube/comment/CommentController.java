package com.mytube.comment;

import com.mytube.common.PageResponse;
import com.mytube.dto.Dtos.CommentDto;
import com.mytube.dto.Dtos.CommentRequest;
import com.mytube.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/videos/{videoId}/comments")
    public PageResponse<CommentDto> list(@PathVariable Long videoId,
                                         @AuthenticationPrincipal AuthUser me,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return commentService.list(videoId, me, page, Math.max(1, Math.min(size, 100)));
    }

    @PostMapping("/videos/{videoId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto add(@PathVariable Long videoId, @AuthenticationPrincipal AuthUser me,
                          @Valid @RequestBody CommentRequest req) {
        return commentService.add(videoId, me, req.content());
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser me) {
        commentService.delete(id, me);
    }
}
