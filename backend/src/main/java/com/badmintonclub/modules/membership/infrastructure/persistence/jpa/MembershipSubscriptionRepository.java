package com.badmintonclub.modules.membership.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.membership.domain.MembershipSubscriptionStatus;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;

public interface MembershipSubscriptionRepository extends JpaRepository<MembershipSubscriptionEntity, UUID> {

    @EntityGraph(attributePaths = {"membershipPackage"})
    List<MembershipSubscriptionEntity> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"membershipPackage"})
    Optional<MembershipSubscriptionEntity>
    findFirstByUser_IdAndMembershipPackage_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
            UUID userId,
            UUID packageId,
            MembershipSubscriptionStatus status,
            OffsetDateTime now
    );

    Optional<MembershipSubscriptionEntity> findFirstByUser_IdAndMembershipPackage_IdAndStatusOrderByCreatedAtDesc(
            UUID userId,
            UUID packageId,
            MembershipSubscriptionStatus status
    );

    Optional<MembershipSubscriptionEntity> findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
            UUID userId,
            MembershipSubscriptionStatus status,
            OffsetDateTime now
    );

    long countByMembershipPackage_Id(UUID packageId);

    @Query("""
        select coalesce(max(p.discountPercent), 0)
        from MembershipSubscriptionEntity s
        join s.membershipPackage p
        where s.user.id = :userId
          and s.status = com.badmintonclub.modules.membership.domain.MembershipSubscriptionStatus.ACTIVE
          and s.expiresAt > :now
          and p.active = true
    """)
    Integer findMaxActiveDiscountPercent(@Param("userId") UUID userId, @Param("now") OffsetDateTime now);
}
