package com.badmintonclub.modules.review.infrastructure.persistence.jpa;

import com.badmintonclub.modules.review.infrastructure.persistence.entity.ReviewHelpfulEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewHelpfulRepository extends JpaRepository<ReviewHelpfulEntity, UUID> {
    long countByReviewId(UUID reviewId);

    boolean existsByReviewIdAndUserId(UUID reviewId, UUID userId);

    Optional<ReviewHelpfulEntity> findByReviewIdAndUserId(UUID reviewId, UUID userId);

    List<ReviewHelpfulEntity> findByReviewId(UUID reviewId);
}
