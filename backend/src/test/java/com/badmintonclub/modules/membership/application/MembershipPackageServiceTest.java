package com.badmintonclub.modules.membership.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.badmintonclub.common.request.membership.CreateMembershipPackageRequest;
import com.badmintonclub.common.response.membership.MembershipSubscriptionResponse;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipPackageEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipPackageRepository;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipSubscriptionRepository;
import com.badmintonclub.modules.membership.domain.MembershipSubscriptionStatus;
import com.badmintonclub.modules.payment.application.VnpayService;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

@ExtendWith(MockitoExtension.class)
class MembershipPackageServiceTest {

    @Mock
    private MembershipPackageRepository packageRepository;

    @Mock
    private MembershipSubscriptionRepository subscriptionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;

    @Mock
    private VnpayService vnpayService;

    @InjectMocks
    private MembershipPackageService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("owner can create a membership package")
    void createPackage_OwnerCanCreatePackage() {
        UUID ownerId = UUID.randomUUID();
        grantRole("ROLE_OWNER");
        when(currentUserFacade.getCurrentUserId()).thenReturn(ownerId);
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(UserEntity.builder().id(ownerId).build()));
        when(packageRepository.save(org.mockito.ArgumentMatchers.any(MembershipPackageEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.createPackage(new CreateMembershipPackageRequest(
                "Gold",
                "Monthly discount",
                BigDecimal.valueOf(199_000),
                30,
                10
        ));

        assertThat(response.getName()).isEqualTo("Gold");
        assertThat(response.getDiscountPercent()).isEqualTo(10);
    }

    @Test
    @DisplayName("paid membership subscription stays pending until payment activation")
    void subscribe_PaidPackageCreatesPendingSubscription() {
        UUID userId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();
        MembershipPackageEntity membershipPackage = MembershipPackageEntity.builder()
                .id(packageId)
                .name("Gold")
                .price(BigDecimal.valueOf(199_000))
                .durationDays(30)
                .discountPercent(10)
                .active(true)
                .owner(UserEntity.builder().id(UUID.randomUUID()).build())
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(subscriptionRepository.findFirstByUser_IdAndMembershipPackage_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(packageId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByUser_IdAndMembershipPackage_IdAndStatusOrderByCreatedAtDesc(
                userId, packageId, MembershipSubscriptionStatus.PENDING
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.save(org.mockito.ArgumentMatchers.any(MembershipSubscriptionEntity.class)))
                .thenAnswer(invocation -> {
                    MembershipSubscriptionEntity entity = invocation.getArgument(0);
                    entity.prePersist();
                    return entity;
                });
        stubMembershipPayment(packageId);

        MembershipSubscriptionResponse response = service.subscribe(packageId);

        assertThat(response.getPackageId()).isEqualTo(packageId);
        assertThat(response.getStatus()).isEqualTo("PENDING");
        assertThat(response.getPaymentUrl()).isEqualTo("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?mock");
        assertThat(response.getExpiresAt()).isAfter(OffsetDateTime.now().plusDays(29));

        org.mockito.ArgumentCaptor<PaymentTransactionEntity> paymentCaptor =
                org.mockito.ArgumentCaptor.forClass(PaymentTransactionEntity.class);
        verify(paymentTransactionRepository).save(paymentCaptor.capture());
        PaymentTransactionEntity savedPayment = paymentCaptor.getValue();
        assertThat(savedPayment.getBookingItem()).isNull();
        assertThat(savedPayment.getMembershipSubscription()).isNotNull();
        assertThat(savedPayment.getMembershipSubscription().getId()).isNotNull();
        assertThat(savedPayment.getTransactionType()).isEqualTo(PaymentTransactionType.MEMBERSHIP);
    }

    @Test
    @DisplayName("free membership subscription becomes active immediately")
    void subscribe_FreePackageCreatesActiveSubscription() {
        UUID userId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();
        MembershipPackageEntity membershipPackage = MembershipPackageEntity.builder()
                .id(packageId)
                .name("Community")
                .price(BigDecimal.ZERO)
                .durationDays(30)
                .discountPercent(5)
                .active(true)
                .owner(UserEntity.builder().id(UUID.randomUUID()).build())
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(subscriptionRepository.findFirstByUser_IdAndMembershipPackage_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(packageId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByUser_IdAndMembershipPackage_IdAndStatusOrderByCreatedAtDesc(
                userId, packageId, MembershipSubscriptionStatus.PENDING
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.save(org.mockito.ArgumentMatchers.any(MembershipSubscriptionEntity.class)))
                .thenAnswer(invocation -> {
                    MembershipSubscriptionEntity entity = invocation.getArgument(0);
                    entity.prePersist();
                    return entity;
                });

        MembershipSubscriptionResponse response = service.subscribe(packageId);

        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        assertThat(response.getExpiresAt()).isAfter(OffsetDateTime.now().plusDays(29));
    }

    @Test
    @DisplayName("user cannot create a second active membership")
    void subscribe_RejectsWhenDifferentActiveMembershipExists() {
        UUID userId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();
        UUID activePackageId = UUID.randomUUID();
        MembershipPackageEntity membershipPackage = MembershipPackageEntity.builder()
                .id(packageId)
                .name("Gold")
                .price(BigDecimal.ZERO)
                .durationDays(30)
                .discountPercent(10)
                .active(true)
                .owner(UserEntity.builder().id(UUID.randomUUID()).build())
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(subscriptionRepository.findFirstByUser_IdAndMembershipPackage_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(packageId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.of(MembershipSubscriptionEntity.builder()
                .membershipPackage(MembershipPackageEntity.builder().id(activePackageId).name("Silver").build())
                .user(UserEntity.builder().id(userId).build())
                .status(MembershipSubscriptionStatus.ACTIVE)
                .startsAt(OffsetDateTime.now())
                .expiresAt(OffsetDateTime.now().plusDays(10))
                .build()));

        assertThatThrownBy(() -> service.subscribe(packageId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cancel your current membership");
    }

    @Test
    @DisplayName("user can cancel own active membership")
    void cancelSubscription_CancelsOwnSubscription() {
        UUID userId = UUID.randomUUID();
        UUID subscriptionId = UUID.randomUUID();
        MembershipSubscriptionEntity subscription = MembershipSubscriptionEntity.builder()
                .id(subscriptionId)
                .membershipPackage(MembershipPackageEntity.builder().id(UUID.randomUUID()).name("Gold").discountPercent(10).build())
                .user(UserEntity.builder().id(userId).build())
                .status(MembershipSubscriptionStatus.ACTIVE)
                .startsAt(OffsetDateTime.now().minusDays(1))
                .expiresAt(OffsetDateTime.now().plusDays(29))
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(subscriptionRepository.findById(subscriptionId)).thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenAnswer(invocation -> invocation.getArgument(0));

        MembershipSubscriptionResponse response = service.cancelSubscription(subscriptionId);

        assertThat(response.getStatus()).isEqualTo("CANCELLED");
    }

    @Test
    @DisplayName("creator can delete membership package when no subscriptions exist")
    void deletePackage_AllowsCreatorWhenNoSubscriptions() {
        UUID ownerId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();
        MembershipPackageEntity membershipPackage = MembershipPackageEntity.builder()
                .id(packageId)
                .owner(UserEntity.builder().id(ownerId).build())
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(ownerId);
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(subscriptionRepository.countByMembershipPackage_Id(packageId)).thenReturn(0L);

        service.deletePackage(packageId);

        verify(packageRepository).delete(membershipPackage);
    }

    @Test
    @DisplayName("membership package delete is blocked when subscriptions exist")
    void deletePackage_BlocksWhenSubscriptionsExist() {
        UUID ownerId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();
        MembershipPackageEntity membershipPackage = MembershipPackageEntity.builder()
                .id(packageId)
                .owner(UserEntity.builder().id(ownerId).build())
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(ownerId);
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(subscriptionRepository.countByMembershipPackage_Id(packageId)).thenReturn(1L);

        assertThatThrownBy(() -> service.deletePackage(packageId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be deleted");
    }

    @Test
    @DisplayName("cancelled pending membership can start a new payment")
    void subscribe_AfterCancelledPendingCreatesNewPendingPayment() {
        UUID userId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();
        MembershipPackageEntity membershipPackage = MembershipPackageEntity.builder()
                .id(packageId)
                .name("Gold")
                .price(BigDecimal.valueOf(199_000))
                .durationDays(30)
                .discountPercent(10)
                .active(true)
                .owner(UserEntity.builder().id(UUID.randomUUID()).build())
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(subscriptionRepository.findFirstByUser_IdAndMembershipPackage_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(packageId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(MembershipSubscriptionStatus.ACTIVE),
                org.mockito.ArgumentMatchers.any(OffsetDateTime.class)
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.findFirstByUser_IdAndMembershipPackage_IdAndStatusOrderByCreatedAtDesc(
                userId, packageId, MembershipSubscriptionStatus.PENDING
        )).thenReturn(Optional.empty());
        when(subscriptionRepository.save(org.mockito.ArgumentMatchers.any(MembershipSubscriptionEntity.class)))
                .thenAnswer(invocation -> {
                    MembershipSubscriptionEntity entity = invocation.getArgument(0);
                    entity.prePersist();
                    return entity;
                });
        stubMembershipPayment(packageId);

        MembershipSubscriptionResponse response = service.subscribe(packageId);

        assertThat(response.getStatus()).isEqualTo("PENDING");
        assertThat(response.getPaymentUrl()).contains("vnpay");
        verify(paymentTransactionRepository).save(org.mockito.ArgumentMatchers.argThat(txn ->
                txn.getMembershipSubscription() != null
                        && txn.getMembershipSubscription().getMembershipPackage().getId().equals(packageId)
                        && txn.getTransactionType() == PaymentTransactionType.MEMBERSHIP
                        && txn.getStatus() == PaymentTransactionStatus.PENDING
        ));
    }

    private void grantRole(String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "user",
                "password",
                java.util.List.of(new SimpleGrantedAuthority(role))
        ));
    }

    private void stubMembershipPayment(UUID packageId) {
        when(paymentTransactionRepository.findFirstByMembershipSubscription_IdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(PaymentTransactionType.MEMBERSHIP),
                org.mockito.ArgumentMatchers.eq(PaymentTransactionStatus.PENDING)
        )).thenReturn(Optional.empty());
        when(vnpayService.createPaymentUrl(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(199_000L),
                org.mockito.ArgumentMatchers.contains("Gold"),
                org.mockito.ArgumentMatchers.anyString()
        )).thenReturn("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?mock");
        when(paymentTransactionRepository.save(org.mockito.ArgumentMatchers.any(PaymentTransactionEntity.class)))
                .thenAnswer(invocation -> {
                    PaymentTransactionEntity entity = invocation.getArgument(0);
                    entity.prePersist();
                    return entity;
                });
    }
}
