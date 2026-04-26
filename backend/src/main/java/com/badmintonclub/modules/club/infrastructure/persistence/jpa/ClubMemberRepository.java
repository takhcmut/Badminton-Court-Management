package com.badmintonclub.modules.club.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.club.domain.model.ClubMemberRole;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubMemberEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubMemberViewProjection;

@Repository
public interface ClubMemberRepository extends JpaRepository<ClubMemberEntity, UUID> {

    Optional<ClubMemberEntity> findByClubIdAndUserId(UUID clubId, UUID userId);

    Optional<ClubMemberEntity> findByClubIdAndUserIdAndIsActiveTrue(UUID clubId, UUID userId);

    boolean existsByClubIdAndUserIdAndIsActiveTrue(UUID clubId, UUID userId);

    boolean existsByClubIdAndUserIdAndRoleAndIsActiveTrue(UUID clubId, UUID userId, ClubMemberRole role);

    long countByClubIdAndIsActiveTrue(UUID clubId);

    long countByClubIdAndRoleAndIsActiveTrue(UUID clubId, ClubMemberRole role);

    @Query(value = """
        select
            cm.user_id as userId,
            coalesce(
                nullif(trim(cast(u.full_name as text)), ''),
                cast(u.email as text)
            ) as fullName,
            cast(u.email as text) as email,
            cast(cm.role as text) as role,
            cm.joined_at as joinedAt
        from app.club_members cm
        join app.auth_users u on u.id = cm.user_id
        where cm.club_id = :clubId
          and cm.is_active = true
          and u.deleted_at is null
        order by
            case
                when cm.role = 'ADMIN' then 0
                when cm.role = 'MANAGER' or cm.role = 'LEADER' then 1
                else 2
            end,
            lower(coalesce(cast(u.full_name as text), cast(u.email as text))),
            cm.joined_at
        """, nativeQuery = true)
    List<ClubMemberViewProjection> findActiveMemberViews(@Param("clubId") UUID clubId);

    @Query(value = """
        select case when count(*) > 0 then true else false end
        from app.club_members cm
        join app.clubs c on c.id = cm.club_id
        where cm.user_id = :userId
          and cm.role = cast(:#{#role.name()} as app.club_member_role)
          and cm.is_active = true
          and c.deleted_at is null
          and c.is_active = true
        """, nativeQuery = true)
    boolean existsActiveClubRoleByUserId(@Param("userId") UUID userId, @Param("role") ClubMemberRole role);

    @Modifying
    @Query("""
        update ClubMemberEntity cm
        set cm.isActive = false
        where cm.clubId = :clubId
        and cm.userId = :userId
        and cm.role <> :adminRole
        and cm.isActive = true
    """)
    int deactivateMember(
        @Param("clubId") UUID clubId,
        @Param("userId") UUID userId,
        @Param("adminRole") ClubMemberRole adminRole
    );
}
