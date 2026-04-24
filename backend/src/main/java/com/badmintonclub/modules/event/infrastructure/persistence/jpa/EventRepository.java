package com.badmintonclub.modules.event.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.event.domain.model.EventStatus;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventEntity;

public interface EventRepository extends JpaRepository<EventEntity, UUID> {

    @EntityGraph(attributePaths = {"organizer", "court"})
    @Query("""
        select e
        from EventEntity e
        where (lower(e.title) like lower(concat('%', :keyword, '%'))
            or lower(e.location) like lower(concat('%', :keyword, '%')))
          and e.visibility = 'PUBLIC'
          and e.status = :status
          and e.startDatetime >= :now
        order by e.startDatetime asc
    """)
    List<EventEntity> findDiscoverEvents(
            @Param("keyword") String keyword,
            @Param("status") EventStatus status,
            @Param("now") OffsetDateTime now
    );

    @EntityGraph(attributePaths = {"organizer", "court"})
    @Query("""
        select distinct e
        from EventEntity e
        join EventRegistrationEntity r on r.event = e
        where r.user.id = :userId
          and r.status = com.badmintonclub.modules.event.domain.model.EventRegistrationStatus.REGISTERED
          and (lower(e.title) like lower(concat('%', :keyword, '%'))
            or lower(e.location) like lower(concat('%', :keyword, '%')))
        order by e.startDatetime asc
    """)
    List<EventEntity> findMyRegistrations(@Param("userId") UUID userId, @Param("keyword") String keyword);

    @EntityGraph(attributePaths = {"organizer", "court"})
    @Query("""
        select distinct e
        from EventEntity e
        left join e.court c
        left join CourtStaffAssignmentEntity a on a.court = c and a.user.id = :userId and a.isActive = true
        where (:isAdmin = true or e.organizer.id = :userId or a.id is not null)
          and (lower(e.title) like lower(concat('%', :keyword, '%'))
            or lower(e.location) like lower(concat('%', :keyword, '%')))
        order by e.startDatetime asc
    """)
    List<EventEntity> findManagedEvents(
            @Param("userId") UUID userId,
            @Param("isAdmin") boolean isAdmin,
            @Param("keyword") String keyword
    );

    @EntityGraph(attributePaths = {"organizer", "court"})
    @Query("select e from EventEntity e where e.id = :id")
    java.util.Optional<EventEntity> findDetailById(@Param("id") UUID id);

    long countByStatusAndStartDatetimeGreaterThanEqual(EventStatus status, OffsetDateTime startDatetime);
}
