package com.badmintonclub.modules.review.infrastructure.persistence.jpa;

import com.badmintonclub.modules.review.infrastructure.persistence.entity.ReviewReplyEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewReplyRepository extends JpaRepository<ReviewReplyEntity, UUID> {

    @EntityGraph(attributePaths = {"user"})
    List<ReviewReplyEntity> findByReviewIdAndStatusOrderByCreatedAtAsc(UUID reviewId, String status);

    @EntityGraph(attributePaths = {"user"})
    List<ReviewReplyEntity> findByReviewIdOrderByCreatedAtAsc(UUID reviewId);

    long countByReviewIdAndStatus(UUID reviewId, String status);
}
