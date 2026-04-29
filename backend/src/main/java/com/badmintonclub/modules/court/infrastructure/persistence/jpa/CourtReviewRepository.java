package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtReview;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourtReviewRepository extends JpaRepository<CourtReview, UUID> {

    @EntityGraph(attributePaths = {"court", "user", "bookingItem", "bookingItem.bookingOrder"})
    @Query("select r from CourtReview r where r.court.id = :courtId and r.status = 'published'")
    List<CourtReview> findByCourtId(@Param("courtId") UUID courtId);

    @EntityGraph(attributePaths = {"court", "user", "bookingItem", "bookingItem.bookingOrder"})
    @Query("select r from CourtReview r where r.court.id = :courtId and r.status = :status")
    List<CourtReview> findByCourtIdAndStatus(@Param("courtId") UUID courtId, @Param("status") String status);

    @EntityGraph(attributePaths = {"court", "user", "bookingItem", "bookingItem.bookingOrder"})
    @Query("select r from CourtReview r where r.bookingItem.id = :bookingItemId and r.user.id = :userId")
    Optional<CourtReview> findByBookingItemIdAndUserId(
            @Param("bookingItemId") UUID bookingItemId,
            @Param("userId") UUID userId
    );

    @Query("""
        select count(r) > 0
        from CourtReview r
        where r.bookingItem.id = :bookingItemId
          and r.user.id = :userId
    """)
    boolean existsByBookingItemIdAndUserId(@Param("bookingItemId") UUID bookingItemId, @Param("userId") UUID userId);

    @EntityGraph(attributePaths = {"court", "user", "bookingItem", "bookingItem.bookingOrder"})
    @Query("""
        select distinct r
        from CourtReview r
        join r.court c
        left join CourtStaffAssignmentEntity a
            on a.court = c and a.user.id = :userId and a.isActive = true
        where (:admin = true or c.ownerUserId = :userId or a.id is not null)
        order by r.createdAt desc
    """)
    List<CourtReview> findManageableReviews(@Param("userId") UUID userId, @Param("admin") boolean admin);

    @EntityGraph(attributePaths = {"court", "user", "bookingItem", "bookingItem.bookingOrder"})
    @Query("""
        select r
        from CourtReview r
        join r.court c
        where r.id = :reviewId
    """)
    Optional<CourtReview> findReviewDetailById(@Param("reviewId") UUID reviewId);
}
