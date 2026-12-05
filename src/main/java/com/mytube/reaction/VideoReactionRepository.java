package com.mytube.reaction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VideoReactionRepository extends JpaRepository<VideoReaction, Long> {
    Optional<VideoReaction> findByVideoIdAndUserId(Long videoId, Long userId);
    long countByVideoIdAndType(Long videoId, VideoReaction.Type type);
}
