package com.mytube.subscription;

import com.mytube.common.ApiException;
import com.mytube.common.PageResponse;
import com.mytube.dto.Dtos.*;
import com.mytube.security.AuthUser;
import com.mytube.user.User;
import com.mytube.user.UserRepository;
import com.mytube.video.VideoRepository;
import com.mytube.video.Visibility;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChannelService {

    private final UserRepository users;
    private final VideoRepository videos;
    private final SubscriptionRepository subscriptions;

    public ChannelService(UserRepository users, VideoRepository videos, SubscriptionRepository subscriptions) {
        this.users = users;
        this.videos = videos;
        this.subscriptions = subscriptions;
    }

    @Transactional(readOnly = true)
    public ChannelDto get(String username, AuthUser me) {
        User u = find(username);
        boolean mine = me != null && me.id().equals(u.getId());
        boolean subscribed = me != null && !mine && subscriptions.existsBySubscriberIdAndChannelId(me.id(), u.getId());
        return new ChannelDto(u.getId(), u.getUsername(), u.getChannelName(), u.getDescription(),
                subscriptions.countByChannelId(u.getId()), videos.countByOwnerId(u.getId()),
                subscribed, mine, u.getCreatedAt());
    }

    /** Public videos of a channel; the owner also sees unlisted and private ones. */
    @Transactional(readOnly = true)
    public PageResponse<VideoSummary> videos(String username, AuthUser me, int page, int size) {
        User u = find(username);
        var p = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        boolean mine = me != null && me.id().equals(u.getId());
        var result = mine
                ? videos.findByOwnerId(u.getId(), p)
                : videos.findByOwnerIdAndVisibility(u.getId(), Visibility.PUBLIC, p);
        return PageResponse.of(result, VideoSummary::of);
    }

    @Transactional
    public ChannelDto updateMine(AuthUser me, UpdateChannelRequest req) {
        if (me == null) throw ApiException.unauthorized();
        User u = users.findById(me.id()).orElseThrow(ApiException::unauthorized);
        u.setChannelName(req.channelName().trim());
        u.setDescription(req.description());
        return get(u.getUsername(), me);
    }

    @Transactional
    public long subscribe(String username, AuthUser me) {
        if (me == null) throw ApiException.unauthorized();
        User channel = find(username);
        if (channel.getId().equals(me.id())) throw ApiException.badRequest("You can't subscribe to yourself");
        if (!subscriptions.existsBySubscriberIdAndChannelId(me.id(), channel.getId())) {
            subscriptions.save(new Subscription(users.getReferenceById(me.id()), channel));
            subscriptions.flush();
        }
        return subscriptions.countByChannelId(channel.getId());
    }

    @Transactional
    public long unsubscribe(String username, AuthUser me) {
        if (me == null) throw ApiException.unauthorized();
        User channel = find(username);
        subscriptions.findBySubscriberIdAndChannelId(me.id(), channel.getId()).ifPresent(subscriptions::delete);
        subscriptions.flush();
        return subscriptions.countByChannelId(channel.getId());
    }

    private User find(String username) {
        return users.findByUsername(username).orElseThrow(() -> ApiException.notFound("Channel"));
    }
}
