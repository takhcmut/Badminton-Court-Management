package com.badmintonclub.modules.payment.infrastructure.persistence.entity;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;

class PaymentTransactionEntityTest {

    @Test
    @DisplayName("membership transaction can be persisted without booking item")
    void prePersist_AllowsMembershipWithoutBookingItem() {
        PaymentTransactionEntity transaction = baseTransaction(PaymentTransactionType.MEMBERSHIP)
                .membershipSubscription(MembershipSubscriptionEntity.builder().id(UUID.randomUUID()).build())
                .build();

        assertThatNoException().isThrownBy(transaction::prePersist);
    }

    @Test
    @DisplayName("booking transaction requires booking item")
    void prePersist_RejectsBookingTransactionWithoutBookingItem() {
        PaymentTransactionEntity transaction = baseTransaction(PaymentTransactionType.DEPOSIT).build();

        assertThatThrownBy(transaction::prePersist)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("bookingItem");
    }

    @Test
    @DisplayName("booking transaction with booking item passes validation")
    void prePersist_AllowsBookingTransactionWithBookingItem() {
        PaymentTransactionEntity transaction = baseTransaction(PaymentTransactionType.DEPOSIT)
                .bookingItem(BookingItemEntity.builder().id(UUID.randomUUID()).build())
                .build();

        assertThatNoException().isThrownBy(transaction::prePersist);
    }

    private PaymentTransactionEntity.PaymentTransactionEntityBuilder baseTransaction(PaymentTransactionType type) {
        return PaymentTransactionEntity.builder()
                .provider(PaymentProvider.VNPAY)
                .txnRef("TXN-" + UUID.randomUUID())
                .amount(50_000L)
                .status(PaymentTransactionStatus.PENDING)
                .transactionType(type);
    }
}
