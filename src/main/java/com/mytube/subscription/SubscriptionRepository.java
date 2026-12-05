package com.mytube.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findBySubscriberIdAndChannelId(Long subscriberId, Long channelId);
    boolean existsBySubscriberIdAndChannelId(Long subscriberId, Long channelId);
    long countByChannelId(Long channelId);

    @Query("SELECT s.channel.id FROM Subscription s WHERE s.subscriber.id = :userId")
    List<Long> findChannelIdsBySubscriberId(@Param("userId") Long userId);
}
