package com.badmintonclub.modules.loyalty.infrastructure.persistence.jpa;

import com.badmintonclub.modules.loyalty.infrastructure.persistence.entity.XpActivityEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface XpActivityRepository extends JpaRepository<XpActivityEntity, UUID> {
    List<XpActivityEntity> findByUserIdOrderByCreatedAtDesc(UUID userId);

    @Query("select coalesce(sum(x.xp), 0) from XpActivityEntity x where x.user.id = :userId")
    int sumXpByUserId(@Param("userId") UUID userId);

    @Query("""
        select coalesce(sum(x.xp), 0)
        from XpActivityEntity x
        where x.user.id = :userId
          and x.type = :type
          and x.sourceEntityType = :sourceEntityType
          and x.sourceEntityId = :sourceEntityId
    """)
    int sumXpByUserAndSource(
            @Param("userId") UUID userId,
            @Param("type") String type,
            @Param("sourceEntityType") String sourceEntityType,
            @Param("sourceEntityId") UUID sourceEntityId
    );

    @Query("""
        select coalesce(sum(x.xp), 0)
        from XpActivityEntity x
        where x.user.id = :userId
          and x.type = 'review_helpful_like'
          and (
            x.sourceEntityType = :helpfulSourceEntityType
            or (x.sourceEntityType = 'review' and x.sourceEntityId = :reviewId)
          )
    """)
    int sumHelpfulLikeXpForReview(
            @Param("userId") UUID userId,
            @Param("reviewId") UUID reviewId,
            @Param("helpfulSourceEntityType") String helpfulSourceEntityType
    );

    boolean existsByUserIdAndTypeAndSourceEntityTypeAndSourceEntityId(
            UUID userId,
            String type,
            String sourceEntityType,
            UUID sourceEntityId
    );
}
