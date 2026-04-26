package com.badmintonclub.modules.club.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubSummaryProjection;

import jakarta.persistence.LockModeType;

@Repository
public interface ClubRepository extends JpaRepository<ClubEntity, UUID> {

    Optional<ClubEntity> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ClubEntity c where c.id = :clubId and c.deletedAt is null")
    Optional<ClubEntity> findByIdForUpdate(@Param("clubId") UUID clubId);

    @Query(
        value = """
            select
                c.id as id,
                cast(c.name as text) as name,
                cast(c.description as text) as description,
                cast(c.city as text) as city,
                cast(c.district as text) as district,
                cast(c.skill_level as text) as skillLevel,
                cast(c.schedule_text as text) as scheduleText,
                cast(c.contact_info as text) as contactInfo,
                cast(c.image_url as text) as imageUrl,
                coalesce(mc.member_count, 0) as memberCount
            from app.clubs c
            left join lateral (
                select count(*) as member_count
                from app.club_members cm
                where cm.club_id = c.id
                  and cm.is_active = true
            ) mc on true
            where c.deleted_at is null
              and c.is_active = true
              and (nullif(trim(:keyword), '') is null or (
                    lower(cast(c.name as text)) like '%' || lower(trim(cast(:keyword as text))) || '%'
                    or lower(coalesce(cast(c.description as text), '')) like '%' || lower(trim(cast(:keyword as text))) || '%'
                    or lower(coalesce(cast(c.district as text), '')) like '%' || lower(trim(cast(:keyword as text))) || '%'
                    or lower(coalesce(cast(c.city as text), '')) like '%' || lower(trim(cast(:keyword as text))) || '%'
              ))
              and (nullif(trim(:skillLevel), '') is null or lower(coalesce(cast(c.skill_level as text), '')) = lower(trim(cast(:skillLevel as text))))
              and (nullif(trim(:district), '') is null or lower(coalesce(cast(c.district as text), '')) = lower(trim(cast(:district as text))))
            order by c.created_at desc, c.id desc
            """,
        countQuery = """
            select count(*)
            from app.clubs c
            where c.deleted_at is null
              and c.is_active = true
              and (nullif(trim(:keyword), '') is null or (
                    lower(cast(c.name as text)) like '%' || lower(trim(cast(:keyword as text))) || '%'
                    or lower(coalesce(cast(c.description as text), '')) like '%' || lower(trim(cast(:keyword as text))) || '%'
                    or lower(coalesce(cast(c.district as text), '')) like '%' || lower(trim(cast(:keyword as text))) || '%'
                    or lower(coalesce(cast(c.city as text), '')) like '%' || lower(trim(cast(:keyword as text))) || '%'
              ))
              and (nullif(trim(:skillLevel), '') is null or lower(coalesce(cast(c.skill_level as text), '')) = lower(trim(cast(:skillLevel as text))))
              and (nullif(trim(:district), '') is null or lower(coalesce(cast(c.district as text), '')) = lower(trim(cast(:district as text))))
            """,
        nativeQuery = true
    )
    Page<ClubSummaryProjection> searchExploreClubs(
        @Param("keyword") String keyword,
        @Param("skillLevel") String skillLevel,
        @Param("district") String district,
        Pageable pageable
    );

    @Query(value = """
        select distinct cast(c.skill_level as text)
        from app.clubs c
        where c.deleted_at is null
          and c.is_active = true
          and c.skill_level is not null
          and trim(cast(c.skill_level as text)) <> ''
        order by cast(c.skill_level as text)
        """, nativeQuery = true)
    List<String> findSkillLevelOptions();

    @Query(value = """
        select distinct cast(c.district as text)
        from app.clubs c
        where c.deleted_at is null
          and c.is_active = true
          and c.district is not null
          and trim(cast(c.district as text)) <> ''
        order by cast(c.district as text)
        """, nativeQuery = true)
    List<String> findDistrictOptions();

    @Query(value = """
        select
            c.id as id,
            cast(c.name as text) as name,
            cast(c.description as text) as description,
            cast(c.city as text) as city,
            cast(c.district as text) as district,
            cast(c.skill_level as text) as skillLevel,
            cast(c.schedule_text as text) as scheduleText,
            cast(c.contact_info as text) as contactInfo,
            cast(c.image_url as text) as imageUrl,
            coalesce(mc.member_count, 0) as memberCount
        from app.clubs c
        left join lateral (
            select count(*) as member_count
            from app.club_members cm
            where cm.club_id = c.id
              and cm.is_active = true
        ) mc on true
        where c.deleted_at is null
          and c.is_active = true
          and exists (
              select 1
              from app.club_members cm
              where cm.club_id = c.id
                and cm.user_id = :userId
                and cm.is_active = true
                and (cm.role = 'ADMIN' or cm.role = 'MANAGER' or cm.role = 'LEADER')
          )
        order by c.created_at desc, c.id desc
        """, nativeQuery = true)
    List<ClubSummaryProjection> findManagedClubSummaries(@Param("userId") UUID userId);

    @Query(value = """
        select
            c.id as id,
            cast(c.name as text) as name,
            cast(c.description as text) as description,
            cast(c.city as text) as city,
            cast(c.district as text) as district,
            cast(c.skill_level as text) as skillLevel,
            cast(c.schedule_text as text) as scheduleText,
            cast(c.contact_info as text) as contactInfo,
            cast(c.image_url as text) as imageUrl,
            coalesce(mc.member_count, 0) as memberCount
        from app.club_members cm
        join app.clubs c on c.id = cm.club_id
        left join lateral (
            select count(*) as member_count
            from app.club_members active_members
            where active_members.club_id = c.id
              and active_members.is_active = true
        ) mc on true
        where cm.user_id = :userId
          and cm.is_active = true
          and cm.role = 'MEMBER'
          and c.deleted_at is null
          and c.is_active = true
        order by cm.joined_at desc, c.id desc
        """, nativeQuery = true)
    List<ClubSummaryProjection> findJoinedClubSummaries(@Param("userId") UUID userId);
}
