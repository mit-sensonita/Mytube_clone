package com.mytube.video;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface VideoRepository extends JpaRepository<Video, Long> {

    @EntityGraph(attributePaths = "owner")
    Page<Video> findByVisibility(Visibility visibility, Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    Page<Video> findByOwnerIdAndVisibility(Long ownerId, Visibility visibility, Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    Page<Video> findByOwnerId(Long ownerId, Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    Page<Video> findByOwnerIdInAndVisibility(Collection<Long> ownerIds, Visibility visibility, Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    @Query("""
            SELECT v FROM Video v
            WHERE v.visibility = com.mytube.video.Visibility.PUBLIC
              AND (LOWER(v.title) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(v.owner.channelName) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Video> search(@Param("q") String query, Pageable pageable);

    @Modifying
    @Query("UPDATE Video v SET v.viewCount = v.viewCount + 1 WHERE v.id = :id")
    void incrementViews(@Param("id") Long id);

    long countByOwnerId(Long ownerId);
}
