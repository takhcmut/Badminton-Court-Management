package com.badmintonclub.modules.payment.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransactionEntity, UUID> {
    Optional<PaymentTransactionEntity> findByTxnRef(String txnRef);
    Optional<PaymentTransactionEntity> findTopByBookingItem_IdOrderByCreatedAtDesc(UUID bookingItemId);
    List<PaymentTransactionEntity> findByBookingItemIdAndStatus(UUID bookingItemId, PaymentTransactionStatus status);

    List<PaymentTransactionEntity> findByBookingItemIdAndTransactionTypeAndStatus(
            UUID bookingItemId,
            PaymentTransactionType transactionType,
            PaymentTransactionStatus status
    );
    
    Optional<PaymentTransactionEntity> findFirstByBookingItemIdAndTransactionTypeOrderByCreatedAtDesc(
            UUID bookingItemId,
            PaymentTransactionType transactionType
    );

    Optional<PaymentTransactionEntity> findFirstByBookingItemIdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
            UUID bookingItemId,
            PaymentTransactionType transactionType,
            PaymentTransactionStatus status
    );

    boolean existsByBookingItemIdAndTransactionTypeAndStatus(
            UUID bookingItemId,
            PaymentTransactionType transactionType,
            PaymentTransactionStatus status
    );

    Optional<PaymentTransactionEntity> findFirstByBookingInviteIdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
        UUID bookingInviteId,
        PaymentTransactionType transactionType,
        PaymentTransactionStatus status
    );

    Optional<PaymentTransactionEntity> findFirstByMembershipSubscription_IdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
            UUID membershipSubscriptionId,
            PaymentTransactionType transactionType,
            PaymentTransactionStatus status
    );

    List<PaymentTransactionEntity> findByBookingInviteIdAndTransactionTypeAndStatus(
            UUID bookingInviteId,
            PaymentTransactionType transactionType,
            PaymentTransactionStatus status
    );

    List<PaymentTransactionEntity> findByBookingInvite_BookingItem_IdAndTransactionType(
            UUID bookingItemId,
            PaymentTransactionType transactionType
    );

    @Query("""
        select coalesce(sum(tx.amount), 0)
        from PaymentTransactionEntity tx
        join tx.bookingItem item
        join item.bookingOrder bookingOrder
        join bookingOrder.bookedByUser bookedByUser
        where bookedByUser.id = :userId
          and tx.transactionType = :transactionType
          and tx.status = :status
    """)
    Long sumAmountByBookedByUserIdAndTransactionTypeAndStatus(
            @Param("userId") UUID userId,
            @Param("transactionType") PaymentTransactionType transactionType,
            @Param("status") PaymentTransactionStatus status
    );

}
