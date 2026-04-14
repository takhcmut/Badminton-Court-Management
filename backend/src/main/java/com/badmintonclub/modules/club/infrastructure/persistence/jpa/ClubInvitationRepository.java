package com.badmintonclub.modules.club.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.club.domain.model.ClubInvitationStatus;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubInvitationEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubInvitationViewProjection;

@Repository
public interface ClubInvitationRepository extends JpaRepository<ClubInvitationEntity, UUID> {

    Optional<ClubInvitationEntity> findByClubIdAndInvitedUserId(UUID clubId, UUID invitedUserId);

    Optional<ClubInvitationEntity> findByClubIdAndInvitedUserIdAndStatus(
        UUID clubId,
        UUID invitedUserId,
        ClubInvitationStatus status
    );

    Optional<ClubInvitationEntity> findByIdAndInvitedUserId(UUID id, UUID invitedUserId);

    @Query(value = """
        select
            ci.id as id,
            ci.club_id as clubId,
            c.name as clubName,
            c.city as city,
            c.district as district,
            c.image_url as clubImageUrl,
            coalesce(
                nullif(trim(cast(inviter.full_name as text)), ''),
                cast(inviter.email as text)
            ) as invitedByName,
            cast(inviter.email as text) as invitedByEmail,
            ci.updated_at as invitedAt
        from app.club_invitations ci
        join app.clubs c on c.id = ci.club_id
        join app.auth_users inviter on inviter.id = ci.invited_by_user_id
        where ci.invited_user_id = :userId
          and ci.status = cast(:#{#status.name()} as app.club_invitation_status)
          and c.deleted_at is null
          and c.is_active = true
          and inviter.deleted_at is null
        order by ci.updated_at desc, ci.id desc
        """, nativeQuery = true)
    List<ClubInvitationViewProjection> findInvitationViewsByInvitedUserIdAndStatus(
        @Param("userId") UUID userId,
        @Param("status") ClubInvitationStatus status
    );

    @Query(value = """
        select ci.invited_user_id
        from app.club_invitations ci
        where ci.club_id = :clubId
          and ci.status = cast(:#{#status.name()} as app.club_invitation_status)
        """, nativeQuery = true)
    List<UUID> findInvitedUserIdsByClubIdAndStatus(
        @Param("clubId") UUID clubId,
        @Param("status") ClubInvitationStatus status
    );
}
