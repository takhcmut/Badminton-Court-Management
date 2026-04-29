package com.badmintonclub.modules.review.infrastructure.persistence.jpa;

import com.badmintonclub.modules.review.infrastructure.persistence.entity.ReviewHelpfulEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewHelpfulRepository extends JpaRepository<ReviewHelpfulEntity, UUID> {
    long countByReviewId(UUID reviewId);

    boolean existsByReviewIdAndUserId(UUID reviewId, UUID userId);

    Optional<ReviewHelpfulEntity> findByReviewIdAndUserId(UUID reviewId, UUID userId);

    List<ReviewHelpfulEntity> findByReviewId(UUID reviewId);

    @Modifying
    @Query(value = """
            insert into app.review_helpful (id, review_id, user_id, created_at)
            values (:id, :reviewId, :userId, now())
            on conflict (review_id, user_id) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("reviewId") UUID reviewId,
            @Param("userId") UUID userId
    );
}
