package com.badmintonclub.modules.staff.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.projection.CourtStaffListItemProjection;
import com.badmintonclub.modules.staff.infrastructure.persistence.projection.MyManagedCourtProjection;

public interface CourtStaffAssignmentRepository extends JpaRepository<CourtStaffAssignmentEntity, UUID> {

    @EntityGraph(attributePaths = {"court", "user", "assignedBy"})
    Optional<CourtStaffAssignmentEntity> findByCourt_IdAndUser_Id(UUID courtId, UUID userId);

    boolean existsByCourt_IdAndUser_IdAndIsActiveTrue(UUID courtId, UUID userId);

    @EntityGraph(attributePaths = {"court", "user", "assignedBy"})
    List<CourtStaffAssignmentEntity> findAllByCourt_IdAndIsActiveTrue(UUID courtId);

    List<CourtStaffAssignmentEntity> findAllByUser_IdAndIsActiveTrue(UUID userId);

    @Query(value = """
        select
            c.id as courtId,
            c.name as courtName,
            c.address_line as addressLine,
            c.ward as ward,
            c.district as district,
            c.city as city
        from app.court_staff_assignments a
        join app.courts c on c.id = a.court_id
        where a.user_id = :userId
          and a.is_active = true
          and c.deleted_at is null
          and c.status = 'ACTIVE'
        order by a.assigned_at asc
        limit 1
        """, nativeQuery = true)
    Optional<MyManagedCourtProjection> findActiveCourtByStaffUserId(@Param("userId") UUID userId);

    @Query(value = """
        select
            a.id as assignmentId,
            u.id as userId,
            u.full_name as fullName,
            u.email as email,
            u.phone as phone,
            a.note as note,
            coalesce(
                jsonb_agg(
                    distinct jsonb_build_object(
                        'id', t.id,
                        'code', t.code,
                        'name', t.name,
                        'color', t.color
                    )
                ) filter (where t.id is not null),
                '[]'::jsonb
            )::text as tagsJson
        from app.court_staff_assignments a
        join app.auth_users u on u.id = a.user_id
        left join app.court_staff_assignment_tags ast
            on ast.assignment_id = a.id
        left join app.court_staff_tags t
            on t.id = ast.tag_id
           and t.is_active = true
        where a.court_id = :courtId
          and a.is_active = true
        group by a.id, u.id, u.full_name, u.email, u.phone, a.note
        order by u.full_name asc nulls last, u.email asc
        """, nativeQuery = true)
    List<CourtStaffListItemProjection> findStaffListByCourtId(@Param("courtId") UUID courtId);

    boolean existsByUser_IdAndIsActiveTrue(UUID userId);

    Optional<CourtStaffAssignmentEntity> findByUser_IdAndCourt_IdAndIsActiveTrue(UUID userId, UUID courtId);

    Optional<CourtStaffAssignmentEntity> findByUser_IdAndIsActiveTrue(UUID userId);

}