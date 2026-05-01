package com.badmintonclub.modules.membership.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.membership.CreateMembershipPackageRequest;
import com.badmintonclub.common.response.membership.MembershipPackageResponse;
import com.badmintonclub.common.response.membership.MembershipSubscriptionResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.membership.domain.MembershipSubscriptionStatus;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipPackageEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipPackageRepository;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipSubscriptionRepository;
import com.badmintonclub.modules.payment.application.VnpayService;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class MembershipPackageService {

    private final MembershipPackageRepository packageRepository;
    private final MembershipSubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final CurrentUserFacade currentUserFacade;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final VnpayService vnpayService;

    @Transactional(readOnly = true)
    public List<MembershipPackageResponse> listAvailablePackages() {
        return packageRepository.findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(this::toPackageResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MembershipPackageResponse> listOwnerPackages() {
        UUID ownerId = currentUserFacade.getCurrentUserId();
        assertOwnerOrAdmin();
        return packageRepository.findByOwner_IdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(this::toPackageResponse)
                .toList();
    }

    public MembershipPackageResponse createPackage(CreateMembershipPackageRequest request) {
        UUID ownerId = currentUserFacade.getCurrentUserId();
        assertOwnerOrAdmin();
        UserEntity owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));
        MembershipPackageEntity saved = packageRepository.save(MembershipPackageEntity.builder()
                .owner(owner)
                .name(request.name().trim())
                .description(blankToNull(request.description()))
                .price(request.price())
                .durationDays(request.durationDays())
                .discountPercent(request.discountPercent())
                .active(true)
                .build());
        return toPackageResponse(saved);
    }

    public MembershipSubscriptionResponse subscribe(UUID packageId) {
        return subscribe(packageId, "127.0.0.1");
    }

    public MembershipSubscriptionResponse subscribe(UUID packageId, String clientIp) {
        UUID userId = currentUserFacade.getCurrentUserId();
        MembershipPackageEntity membershipPackage = packageRepository.findById(packageId)
                .filter(pkg -> Boolean.TRUE.equals(pkg.getActive()))
                .orElseThrow(() -> new NotFoundException("MEMBERSHIP_PACKAGE_NOT_FOUND", "Membership package was not found"));
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));
        OffsetDateTime now = OffsetDateTime.now();

        MembershipSubscriptionEntity existing = subscriptionRepository
                .findFirstByUser_IdAndMembershipPackage_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                        userId,
                        packageId,
                        MembershipSubscriptionStatus.ACTIVE,
                        now
                )
                .orElse(null);
        if (existing != null) {
            return toSubscriptionResponse(existing);
        }

        MembershipSubscriptionEntity activeSubscription = subscriptionRepository
                .findFirstByUser_IdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                        userId,
                        MembershipSubscriptionStatus.ACTIVE,
                        now
                )
                .orElse(null);
        if (activeSubscription != null) {
            throw new BadRequestException(
                    "ACTIVE_MEMBERSHIP_EXISTS",
                    "Cancel your current membership before subscribing to another package"
            );
        }

        MembershipSubscriptionEntity pending = subscriptionRepository
                .findFirstByUser_IdAndMembershipPackage_IdAndStatusOrderByCreatedAtDesc(
                        userId,
                        packageId,
                        MembershipSubscriptionStatus.PENDING
                )
                .orElse(null);
        if (pending != null) {
            return toSubscriptionResponse(pending, createOrReuseMembershipPayment(pending, clientIp));
        }

        MembershipSubscriptionEntity saved = subscriptionRepository.save(MembershipSubscriptionEntity.builder()
                .membershipPackage(membershipPackage)
                .user(user)
                .status(isFree(membershipPackage) ? MembershipSubscriptionStatus.ACTIVE : MembershipSubscriptionStatus.PENDING)
                .startsAt(now)
                .expiresAt(now.plusDays(membershipPackage.getDurationDays()))
                .build());
        PaymentTransactionEntity payment = saved.getStatus() == MembershipSubscriptionStatus.PENDING
                ? createOrReuseMembershipPayment(saved, clientIp)
                : null;
        return toSubscriptionResponse(saved, payment);
    }

    public MembershipSubscriptionResponse cancelSubscription(UUID subscriptionId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        MembershipSubscriptionEntity subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new NotFoundException("MEMBERSHIP_SUBSCRIPTION_NOT_FOUND", "Membership subscription was not found"));
        if (subscription.getUser() == null || !userId.equals(subscription.getUser().getId())) {
            throw new ForbiddenException("MEMBERSHIP_SUBSCRIPTION_FORBIDDEN", "You cannot cancel this membership subscription");
        }
        if (subscription.getStatus() == MembershipSubscriptionStatus.CANCELLED) {
            return toSubscriptionResponse(subscription);
        }
        subscription.setStatus(MembershipSubscriptionStatus.CANCELLED);
        return toSubscriptionResponse(subscriptionRepository.save(subscription));
    }

    public void deletePackage(UUID packageId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        MembershipPackageEntity membershipPackage = packageRepository.findById(packageId)
                .orElseThrow(() -> new NotFoundException("MEMBERSHIP_PACKAGE_NOT_FOUND", "Membership package was not found"));
        boolean admin = hasRole("ROLE_ADMIN");
        boolean owner = membershipPackage.getOwner() != null && userId.equals(membershipPackage.getOwner().getId());
        if (!admin && !owner) {
            throw new ForbiddenException("MEMBERSHIP_OWNER_FORBIDDEN", "Only the creator or an admin can delete this membership package");
        }
        if (subscriptionRepository.countByMembershipPackage_Id(packageId) > 0) {
            throw new BadRequestException(
                    "MEMBERSHIP_PACKAGE_HAS_SUBSCRIBERS",
                    "Membership package cannot be deleted after subscriptions exist"
            );
        }
        packageRepository.delete(membershipPackage);
    }

    @Transactional(readOnly = true)
    public List<MembershipSubscriptionResponse> listMySubscriptions() {
        UUID userId = currentUserFacade.getCurrentUserId();
        return subscriptionRepository.findByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toSubscriptionResponse)
                .toList();
    }

    private void assertOwnerOrAdmin() {
        if (!hasRole("ROLE_OWNER") && !hasRole("ROLE_ADMIN")) {
            throw new ForbiddenException("MEMBERSHIP_OWNER_FORBIDDEN", "Only owners can manage membership packages");
        }
    }

    private boolean hasRole(String role) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }

    private MembershipPackageResponse toPackageResponse(MembershipPackageEntity entity) {
        return MembershipPackageResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .durationDays(entity.getDurationDays())
                .discountPercent(entity.getDiscountPercent())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private MembershipSubscriptionResponse toSubscriptionResponse(MembershipSubscriptionEntity entity) {
        return toSubscriptionResponse(entity, null);
    }

    private MembershipSubscriptionResponse toSubscriptionResponse(
            MembershipSubscriptionEntity entity,
            PaymentTransactionEntity payment
    ) {
        MembershipPackageEntity membershipPackage = entity.getMembershipPackage();
        return MembershipSubscriptionResponse.builder()
                .id(entity.getId())
                .packageId(membershipPackage.getId())
                .packageName(membershipPackage.getName())
                .discountPercent(membershipPackage.getDiscountPercent())
                .status(entity.getStatus().name())
                .startsAt(entity.getStartsAt())
                .expiresAt(entity.getExpiresAt())
                .paymentUrl(payment != null ? payment.getPaymentUrl() : null)
                .paymentAmount(payment != null ? payment.getAmount() : null)
                .build();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private boolean isFree(MembershipPackageEntity membershipPackage) {
        return membershipPackage.getPrice() == null || membershipPackage.getPrice().signum() <= 0;
    }

    private PaymentTransactionEntity createOrReuseMembershipPayment(
            MembershipSubscriptionEntity subscription,
            String clientIp
    ) {
        long amount = subscription.getMembershipPackage().getPrice().longValue();
        PaymentTransactionEntity existingPending = paymentTransactionRepository
                .findFirstByMembershipSubscription_IdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
                        subscription.getId(),
                        PaymentTransactionType.MEMBERSHIP,
                        PaymentTransactionStatus.PENDING
                )
                .filter(txn -> Long.valueOf(amount).equals(txn.getAmount()))
                .filter(txn -> vnpayService.isPaymentUrlStillActive(txn.getCreatedAt()))
                .orElse(null);
        if (existingPending != null) {
            return existingPending;
        }

        PaymentTransactionEntity txn = PaymentTransactionEntity.builder()
                .id(UUID.randomUUID())
                .membershipSubscription(subscription)
                .provider(PaymentProvider.VNPAY)
                .txnRef("MEM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24))
                .amount(amount)
                .transactionType(PaymentTransactionType.MEMBERSHIP)
                .status(PaymentTransactionStatus.PENDING)
                .orderInfo("Membership " + subscription.getMembershipPackage().getName())
                .build();
        String paymentUrl = vnpayService.createPaymentUrl(
                txn.getTxnRef(),
                amount,
                txn.getOrderInfo(),
                clientIp
        );
        txn.setPaymentUrl(paymentUrl);
        return paymentTransactionRepository.save(txn);
    }
}
