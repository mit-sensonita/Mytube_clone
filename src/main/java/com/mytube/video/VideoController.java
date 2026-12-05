package com.mytube.video;

import com.mytube.common.PageResponse;
import com.mytube.dto.Dtos.*;
import com.mytube.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    /** Home page: newest public videos. */
    @GetMapping
    public PageResponse<VideoSummary> latest(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "24") int size) {
        return videoService.latest(page, clamp(size));
    }

    @GetMapping("/trending")
    public PageResponse<VideoSummary> trending(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "24") int size) {
        return videoService.trending(page, clamp(size));
    }

    @GetMapping("/search")
    public PageResponse<VideoSummary> search(@RequestParam(name = "q", required = false) String q,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "24") int size) {
        return videoService.search(q, page, clamp(size));
    }

    /** Videos from channels I subscribe to. */
    @GetMapping("/feed/subscriptions")
    public PageResponse<VideoSummary> subscriptionFeed(@AuthenticationPrincipal AuthUser me,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "24") int size) {
        return videoService.subscriptionFeed(me, page, clamp(size));
    }

    @GetMapping("/{id}")
    public VideoDetail watch(@PathVariable Long id, @AuthenticationPrincipal AuthUser me) {
        return videoService.watch(id, me);
    }

    /**
     * Streams the video file. Spring handles the HTTP "Range" header automatically
     * for Resource responses, so seeking in the player works.
     */
    @GetMapping("/{id}/stream")
    public ResponseEntity<Resource> stream(@PathVariable Long id, @AuthenticationPrincipal AuthUser me) {
        var file = videoService.streamFile(id, me);
        MediaType type = MediaType.parseMediaType(file.contentType());
        return ResponseEntity.ok().contentType(type).body(file.resource());
    }

    @GetMapping("/{id}/thumbnail")
    public ResponseEntity<Resource> thumbnail(@PathVariable Long id, @AuthenticationPrincipal AuthUser me) {
        Resource img = videoService.thumbnail(id, me);
        MediaType type = MediaTypeFactory.getMediaType(img).orElse(MediaType.IMAGE_JPEG);
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
                .body(img);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public VideoSummary upload(@AuthenticationPrincipal AuthUser me,
                               @RequestPart("file") MultipartFile file,
                               @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail,
                               @RequestParam("title") String title,
                               @RequestParam(value = "description", required = false) String description,
                               @RequestParam(value = "visibility", defaultValue = "PUBLIC") Visibility visibility) {
        return videoService.upload(me, file, thumbnail, title, description, visibility);
    }

    @PutMapping("/{id}")
    public VideoSummary update(@PathVariable Long id, @AuthenticationPrincipal AuthUser me,
                               @Valid @RequestBody UpdateVideoRequest req) {
        return videoService.update(id, me, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser me) {
        videoService.delete(id, me);
    }

    @PostMapping("/{id}/reaction")
    public ReactionResponse react(@PathVariable Long id, @AuthenticationPrincipal AuthUser me,
                                  @Valid @RequestBody ReactionRequest req) {
        return videoService.react(id, me, req.type());
    }

    private static int clamp(int size) {
        return Math.max(1, Math.min(size, 50));
    }
}
