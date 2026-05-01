package com.badmintonclub.modules.payment.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "payment_transactions", schema = "app")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransactionEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_item_id")
    private BookingItemEntity bookingItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_invite_id")
    private BookingInviteEntity bookingInvite;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "membership_subscription_id")
    private MembershipSubscriptionEntity membershipSubscription;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, length = 50)
    private PaymentProvider provider;

    @Column(name = "txn_ref", nullable = false, unique = true, length = 100)
    private String txnRef;

    @Column(nullable = false)
    private Long amount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, length = 30)
    private PaymentTransactionStatus status;

    @Column(name = "payment_url", columnDefinition = "TEXT")
    private String paymentUrl;

    @Column(name = "order_info", length = 255)
    private String orderInfo;

    @Column(name = "vnp_transaction_no", length = 100)
    private String vnpTransactionNo;

    @Column(name = "bank_code", length = 50)
    private String bankCode;

    @Column(name = "response_code", length = 10)
    private String responseCode;

    @Column(name = "transaction_status", length = 10)
    private String transactionStatus;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Column(name = "raw_response", columnDefinition = "TEXT")
    private String rawResponse;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "transaction_type", nullable = false)
    private PaymentTransactionType transactionType;

    @PrePersist
    public void prePersist() {
        validateAssociations();
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    public void preUpdate() {
        validateAssociations();
        updatedAt = OffsetDateTime.now();
    }

    private void validateAssociations() {
        if (transactionType == null) {
            return;
        }
        switch (transactionType) {
            case DEPOSIT, FINAL_CHARGE, REFUND -> {
                if (bookingItem == null) {
                    throw new IllegalStateException("Booking payment transactions require bookingItem");
                }
            }
            case INVITE_SHARE -> {
                if (bookingItem == null || bookingInvite == null) {
                    throw new IllegalStateException("Invite share payment transactions require bookingItem and bookingInvite");
                }
            }
            case MEMBERSHIP -> {
                if (membershipSubscription == null) {
                    throw new IllegalStateException("Membership payment transactions require membershipSubscription");
                }
            }
        }
    }
}
