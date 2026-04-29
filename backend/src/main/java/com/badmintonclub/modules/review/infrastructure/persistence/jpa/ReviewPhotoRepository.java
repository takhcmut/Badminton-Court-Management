package com.badmintonclub.modules.review.infrastructure.persistence.jpa;

import com.badmintonclub.modules.review.infrastructure.persistence.entity.ReviewPhotoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewPhotoRepository extends JpaRepository<ReviewPhotoEntity, UUID> {
    List<ReviewPhotoEntity> findByReviewIdOrderBySortOrderAsc(UUID reviewId);
}
