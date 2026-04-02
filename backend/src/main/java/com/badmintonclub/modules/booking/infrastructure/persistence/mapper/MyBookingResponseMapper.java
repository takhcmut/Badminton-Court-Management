package com.badmintonclub.modules.booking.infrastructure.persistence.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.response.booking.MyBookingItemResponse;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MyBookingResponseMapper {

    private static final BigDecimal DEPOSIT_RATE = new BigDecimal("0.5");

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    public MyBookingItemResponse toResponse(BookingItemEntity item, UUID currentUserId) {
        BigDecimal totalPrice = safe(item.getPrice());
        BigDecimal depositAmount = totalPrice.multiply(DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);
        BigDecimal remainingAmount = totalPrice.subtract(depositAmount).max(BigDecimal.ZERO);

        OffsetDateTime depositExpiredAt = resolveDepositExpiredAt(item);
        String depositPaymentUrl = resolveDepositPaymentUrl(item);

        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(item.getId())
                .orElse(null);

        boolean hasRepresentative = representative != null && representative.getCancelledAt() == null;

        boolean isRepresentative = hasRepresentative
                && representative.getRepresentativeUser() != null
                && representative.getRepresentativeUser().getId().equals(currentUserId);

        int participantCount = (int) bookingParticipantRepository.countByBookingItemId(item.getId());

        Integer targetPlayerCount = item.getTargetPlayerCount();
        int pendingInviteCount = 0;
        int availableSlots = Math.max((targetPlayerCount == null ? 0 : targetPlayerCount) - participantCount, 0);

        boolean hasPaidDeposit = paymentCheckinEligibilityService.hasPaidDeposit(item.getId());
        long unpaidInviteShareCount = paymentCheckinEligibilityService.countUnpaidRequiredInviteShares(item.getId());
        boolean hasUnpaidRequiredInviteShares = unpaidInviteShareCount > 0;
        boolean checkinPaymentReady = paymentCheckinEligibilityService.canCheckIn(item.getId());

        return MyBookingItemResponse.builder()
                .bookingOrderId(item.getBookingOrder().getId())
                .bookingItemId(item.getId())
                .courtId(item.getCourt() != null ? item.getCourt().getId() : null)
                .bookingCode(resolveBookingCode(item))
                .venueName(resolveVenueName(item))
                .courtName(resolveCourtName(item))
                .status(item.getStatus().name())
                .paymentStatus(item.getPaymentStatus() != null ? item.getPaymentStatus().name() : null)
                .startTime(item.getStartTime())
                .endTime(item.getEndTime())
                .totalPrice(totalPrice)
                .depositAmount(depositAmount)
                .remainingAmount(remainingAmount)
                .participantCount(participantCount)
                .pendingInviteCount(pendingInviteCount)
                .availableSlots(availableSlots)
                .targetPlayerCount(targetPlayerCount)
                .maxParticipants(targetPlayerCount)
                .playerCountLocked(item.getPlayerCountLocked())
                .canManage(isRepresentative)
                .canCancel(canCancel(item))
                .canPayDeposit(canPayDeposit(item, depositExpiredAt, isRepresentative))
                .canShowQr(canShowQr(item, checkinPaymentReady))
                .bookedByRepresentative(hasRepresentative)
                .isRepresentative(isRepresentative)
                .approvedAt(item.getApprovedAt())
                .depositExpiredAt(depositExpiredAt)
                .hasPaidDeposit(hasPaidDeposit)
                .hasUnpaidRequiredInviteShares(hasUnpaidRequiredInviteShares)
                .unpaidRequiredInviteShareCount((int) unpaidInviteShareCount)
                .checkinPaymentReady(checkinPaymentReady)
                .manageUrl(resolveManageUrl(item, isRepresentative))
                .rebookUrl(resolveRebookUrl(item))
                .depositPaymentUrl(depositPaymentUrl)
                .build();
    }

    private boolean canCancel(BookingItemEntity item) {
        if (item.getCancelledAt() != null) return false;

        return item.getStatus() == BookingStatus.PENDING
                || item.getStatus() == BookingStatus.CONFIRMED;
    }

    private boolean canPayDeposit(
            BookingItemEntity item,
            OffsetDateTime depositExpiredAt,
            boolean isRepresentative
    ) {
        if (!isRepresentative) return false;
        if (item.getCancelledAt() != null) return false;
        if (item.getStatus() != BookingStatus.CONFIRMED) return false;
        if (depositExpiredAt != null && OffsetDateTime.now().isAfter(depositExpiredAt)) return false;

        return item.getPaymentStatus() == PaymentStatus.UNPAID
                || item.getPaymentStatus() == PaymentStatus.PENDING
                || item.getPaymentStatus() == PaymentStatus.FAILED
                || item.getPaymentStatus() == PaymentStatus.CANCELLED;
    }

    private boolean canShowQr(BookingItemEntity item, boolean checkinPaymentReady) {
        return item.getCancelledAt() == null
                && item.getStatus() == BookingStatus.CONFIRMED
                && checkinPaymentReady;
    }

    private OffsetDateTime resolveDepositExpiredAt(BookingItemEntity item) {
        return item.getApprovedAt() != null ? item.getApprovedAt().plusHours(12) : null;
    }

    private String resolveDepositPaymentUrl(BookingItemEntity item) {
        return paymentTransactionRepository
                .findFirstByBookingItemIdAndTransactionTypeOrderByCreatedAtDesc(
                        item.getId(),
                        PaymentTransactionType.DEPOSIT
                )
                .filter(txn -> txn.getStatus() == PaymentTransactionStatus.PENDING)
                .map(PaymentTransactionEntity::getPaymentUrl)
                .orElse(null);
    }

    private String resolveBookingCode(BookingItemEntity item) {
        return item.getId().toString().substring(0, 8).toUpperCase();
    }

    private String resolveVenueName(BookingItemEntity item) {
        return item.getCourt() != null ? item.getCourt().getName() : null;
    }

    private String resolveCourtName(BookingItemEntity item) {
        return item.getCourt() != null ? item.getCourt().getName() : null;
    }

    private String resolveManageUrl(BookingItemEntity item, boolean isRepresentative) {
        if (!isRepresentative) {
            return null;
        }
        return "/booking-items/" + item.getId() + "/manage";
    }

    private String resolveRebookUrl(BookingItemEntity item) {
        return item.getCourt() != null ? "/courts/" + item.getCourt().getId() : null;
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}