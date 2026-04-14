package com.badmintonclub.modules.club.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.club.domain.model.ClubJoinRequestStatus;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubJoinRequestEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubJoinRequestViewProjection;

@Repository
public interface ClubJoinRequestRepository extends JpaRepository<ClubJoinRequestEntity, UUID> {

    Optional<ClubJoinRequestEntity> findByClubIdAndUserId(UUID clubId, UUID userId);

    Optional<ClubJoinRequestEntity> findByIdAndClubId(UUID id, UUID clubId);

    List<ClubJoinRequestEntity> findByClubIdAndStatus(UUID clubId, ClubJoinRequestStatus status);

    long countByClubIdAndStatus(UUID clubId, ClubJoinRequestStatus status);

    @Query(value = """
        select
            jr.id as id,
            jr.user_id as userId,
            coalesce(
                nullif(trim(cast(u.full_name as text)), ''),
                cast(u.email as text)
            ) as fullName,
            cast(u.email as text) as email,
            cast(jr.message as text) as message,
            jr.created_at as createdAt
        from app.club_join_requests jr
        join app.auth_users u on u.id = jr.user_id
        where jr.club_id = :clubId
          and jr.status = cast(:#{#status.name()} as app.join_request_status)
          and u.deleted_at is null
        order by jr.created_at asc
        """, nativeQuery = true)
    List<ClubJoinRequestViewProjection> findRequestViewsByClubIdAndStatus(
        @Param("clubId") UUID clubId,
        @Param("status") ClubJoinRequestStatus status
    );
}
