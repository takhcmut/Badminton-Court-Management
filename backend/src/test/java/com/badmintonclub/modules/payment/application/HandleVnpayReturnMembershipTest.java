package com.badmintonclub.modules.payment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.membership.domain.MembershipSubscriptionStatus;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipPackageEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipSubscriptionRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HandleVnpayReturnMembershipTest {

    @Mock
    private VnpayService vnpayService;

    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;

    @Mock
    private BookingItemRepository bookingItemRepository;

    @Mock
    private BookingInviteRepository bookingInviteRepository;

    @Mock
    private BookingParticipantRepository bookingParticipantRepository;

    @Mock
    private DomainEventBus domainEventBus;

    @Mock
    private PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    @Mock
    private CheckoutRewardService checkoutRewardService;

    @Mock
    private MembershipSubscriptionRepository membershipSubscriptionRepository;

    @InjectMocks
    private HandleVnpayReturn handleVnpayReturn;

    @Test
    @DisplayName("successful membership payment activates pending subscription")
    void execute_MembershipSuccessActivatesSubscription() {
        UUID subscriptionId = UUID.randomUUID();
        MembershipSubscriptionEntity subscription = MembershipSubscriptionEntity.builder()
                .id(subscriptionId)
                .membershipPackage(MembershipPackageEntity.builder()
                        .id(UUID.randomUUID())
                        .name("Gold")
                        .price(BigDecimal.valueOf(199_000))
                        .durationDays(30)
                        .discountPercent(10)
                        .build())
                .status(MembershipSubscriptionStatus.PENDING)
                .startsAt(OffsetDateTime.now().minusHours(1))
                .expiresAt(OffsetDateTime.now().plusDays(30))
                .build();
        PaymentTransactionEntity transaction = PaymentTransactionEntity.builder()
                .id(UUID.randomUUID())
                .membershipSubscription(subscription)
                .provider(PaymentProvider.VNPAY)
                .txnRef("MEM-123")
                .amount(199_000L)
                .transactionType(PaymentTransactionType.MEMBERSHIP)
                .status(PaymentTransactionStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();

        when(vnpayService.verifySignature(anyMap())).thenReturn(true);
        when(paymentTransactionRepository.findByTxnRef("MEM-123")).thenReturn(Optional.of(transaction));
        when(paymentTransactionRepository.save(transaction)).thenReturn(transaction);
        when(membershipSubscriptionRepository.save(subscription)).thenReturn(subscription);

        String message = handleVnpayReturn.execute(Map.of(
                "vnp_TxnRef", "MEM-123",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00",
                "vnp_SecureHash", "mock"
        ));

        assertThat(message).isEqualTo("Transaction successful");
        assertThat(transaction.getStatus()).isEqualTo(PaymentTransactionStatus.PAID);
        assertThat(subscription.getStatus()).isEqualTo(MembershipSubscriptionStatus.ACTIVE);
        assertThat(subscription.getExpiresAt()).isAfter(OffsetDateTime.now().plusDays(29));
        verify(membershipSubscriptionRepository).save(subscription);
    }
}
