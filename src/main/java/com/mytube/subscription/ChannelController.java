package com.mytube.subscription;

import com.mytube.common.PageResponse;
import com.mytube.dto.Dtos.*;
import com.mytube.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/channels")
public class ChannelController {

    private final ChannelService channelService;

    public ChannelController(ChannelService channelService) {
        this.channelService = channelService;
    }

    @GetMapping("/{username}")
    public ChannelDto get(@PathVariable String username, @AuthenticationPrincipal AuthUser me) {
        return channelService.get(username, me);
    }

    @GetMapping("/{username}/videos")
    public PageResponse<VideoSummary> videos(@PathVariable String username,
                                             @AuthenticationPrincipal AuthUser me,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "24") int size) {
        return channelService.videos(username, me, page, Math.max(1, Math.min(size, 50)));
    }

    @PutMapping("/me")
    public ChannelDto updateMine(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody UpdateChannelRequest req) {
        return channelService.updateMine(me, req);
    }

    @PostMapping("/{username}/subscribe")
    public Map<String, Object> subscribe(@PathVariable String username, @AuthenticationPrincipal AuthUser me) {
        return Map.of("subscribed", true, "subscriberCount", channelService.subscribe(username, me));
    }

    @DeleteMapping("/{username}/subscribe")
    public Map<String, Object> unsubscribe(@PathVariable String username, @AuthenticationPrincipal AuthUser me) {
        return Map.of("subscribed", false, "subscriberCount", channelService.unsubscribe(username, me));
    }
}
