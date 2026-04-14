package com.badmintonclub.modules.booking.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.response.booking.MyBookingItemResponse;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.MyBookingProjection;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetMyBookings {

    private static final BigDecimal DEPOSIT_RATE = new BigDecimal("0.5");

    private final BookingOrderRepository bookingOrderRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    public List<MyBookingItemResponse> execute(UUID userId, String tab) {
        List<MyBookingProjection> rows = bookingOrderRepository.findMyBookings(userId);
        OffsetDateTime now = OffsetDateTime.now();

        return rows.stream()
                .map(row -> toResponse(row, userId, now))
                .filter(x -> matchTab(x.getStatus(), tab))
                .toList();
    }

    private MyBookingItemResponse toResponse(MyBookingProjection row, UUID userId, OffsetDateTime now) {
        BigDecimal totalPrice = safe(row.getTotalPrice());
        BigDecimal depositAmount = totalPrice.multiply(DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);
        BigDecimal remainingAmount = totalPrice.subtract(depositAmount).max(BigDecimal.ZERO);
        OffsetDateTime depositExpiredAt =
                row.getApprovedAt() != null ? row.getApprovedAt().plusHours(12) : null;
        UUID bookingItemId = row.getBookingItemId();

        BookingInviteEntity currentParticipation = bookingItemId == null
                ? null
                : bookingInviteRepository
                        .findFirstByBookingItemIdAndInvitedUserIdAndCancelledAtIsNullOrderByCreatedAtDesc(bookingItemId, userId)
                        .orElse(null);

        boolean isRepresentative = Boolean.TRUE.equals(row.getIsRepresentative());
        boolean bookedByRepresentative = Boolean.TRUE.equals(row.getBookedByRepresentative());

        String displayStatus = resolveDisplayStatus(row, currentParticipation, isRepresentative, now);
        String paymentStatus = resolveDisplayPaymentStatus(row, currentParticipation, isRepresentative);

        int participantCount = bookingItemId == null
                ? (row.getParticipantCount() == null ? 0 : row.getParticipantCount().intValue())
                : Math.toIntExact(paymentCheckinEligibilityService.countConfirmedParticipants(bookingItemId));
        int pendingInviteCount = row.getPendingInviteCount() == null ? 0 : row.getPendingInviteCount().intValue();
        int targetPlayerCount = row.getTargetPlayerCount() == null ? 0 : row.getTargetPlayerCount();
        int availableSlots = Math.max(targetPlayerCount - participantCount, 0);

        boolean canManage =
                isRepresentative
                        && !"CANCELLED".equalsIgnoreCase(displayStatus)
                        && (row.getEndTime() == null || row.getEndTime().isAfter(now));

        boolean canCancel =
                isRepresentative
                        && bookingItemId != null
                        && !"CANCELLED".equalsIgnoreCase(displayStatus)
                        && row.getStartTime() != null
                        && row.getStartTime().isAfter(now)
                        && (
                                "PENDING".equalsIgnoreCase(row.getStatus())
                                        || "CONFIRMED".equalsIgnoreCase(row.getStatus())
                        );

        boolean statusEligibleForDeposit =
                "CONFIRMED".equalsIgnoreCase(row.getStatus())
                        || "PENDING".equalsIgnoreCase(row.getStatus());

        boolean canPayDeposit =
                isRepresentative
                        && statusEligibleForDeposit
                        && !isDepositExpired(depositExpiredAt, now)
                        && isPayablePaymentStatus(row.getPaymentStatus());

        boolean hasPaidDeposit = bookingItemId != null
                && paymentCheckinEligibilityService.hasPaidDeposit(bookingItemId);

        long unpaidInviteShareCount = bookingItemId != null
                ? paymentCheckinEligibilityService.countUnpaidRequiredInviteShares(bookingItemId)
                : 0L;

        boolean hasUnpaidRequiredInviteShares = unpaidInviteShareCount > 0;

        boolean checkinPaymentReady = bookingItemId != null
                && paymentCheckinEligibilityService.canCheckIn(bookingItemId);

        boolean participationAccepted = currentParticipation != null
                && currentParticipation.getStatus() == BookingInviteStatus.ACCEPTED;

        boolean canShowQr =
                bookingItemId != null
                        && !"CANCELLED".equalsIgnoreCase(displayStatus)
                        && !"PENDING".equalsIgnoreCase(displayStatus)
                        && "CONFIRMED".equalsIgnoreCase(row.getStatus())
                        && checkinPaymentReady
                        && (isRepresentative || participationAccepted);

        boolean canAcceptInvite = currentParticipation != null
                && currentParticipation.getSource() == BookingParticipantSource.HOST_INVITED
                && currentParticipation.getStatus() == BookingInviteStatus.PENDING;

        boolean canSelfReject = canAcceptInvite;
        boolean canSelfCancel = currentParticipation != null && canParticipantCancel(currentParticipation);
        boolean canPayShare = currentParticipation != null && canParticipantPayShare(currentParticipation);

        String sessionUrl = bookingItemId != null ? "/booking-session/" + bookingItemId : null;

        return MyBookingItemResponse.builder()
                .bookingOrderId(row.getBookingOrderId())
                .bookingItemId(bookingItemId)
                .courtId(row.getCourtId())
                .bookingCode(row.getBookingOrderId() != null
                        ? row.getBookingOrderId().toString().substring(0, 8).toUpperCase()
                        : "-")
                .venueName(row.getVenueName())
                .courtName(row.getCourtName())
                .status(displayStatus)
                .paymentStatus(paymentStatus)
                .startTime(row.getStartTime())
                .endTime(row.getEndTime())
                .totalPrice(totalPrice)
                .depositAmount(depositAmount)
                .remainingAmount(remainingAmount)
                .shareAmount(row.getShareAmount())
                .participantCount(participantCount)
                .pendingInviteCount(pendingInviteCount)
                .availableSlots(availableSlots)
                .targetPlayerCount(row.getTargetPlayerCount())
                .maxParticipants(row.getTargetPlayerCount())
                .playerCountLocked(Boolean.TRUE.equals(row.getPlayerCountLocked()))
                .canManage(canManage)
                .canCancel(canCancel)
                .canPayDeposit(canPayDeposit)
                .canShowQr(canShowQr)
                .bookedByRepresentative(bookedByRepresentative)
                .isRepresentative(isRepresentative)
                .approvedAt(row.getApprovedAt())
                .depositExpiredAt(depositExpiredAt)
                .hasPaidDeposit(hasPaidDeposit)
                .hasUnpaidRequiredInviteShares(hasUnpaidRequiredInviteShares)
                .unpaidRequiredInviteShareCount((int) unpaidInviteShareCount)
                .checkinPaymentReady(checkinPaymentReady)
                .participationId(currentParticipation != null ? currentParticipation.getId() : null)
                .participationSource(currentParticipation != null && currentParticipation.getSource() != null
                        ? currentParticipation.getSource().name()
                        : null)
                .participationStatus(currentParticipation != null
                        ? toBusinessStatus(currentParticipation.getStatus())
                        : null)
                .participationPaymentStatus(currentParticipation != null && currentParticipation.getSharePaymentStatus() != null
                        ? currentParticipation.getSharePaymentStatus().name()
                        : null)
                .canAcceptInvite(canAcceptInvite)
                .canSelfReject(canSelfReject)
                .canSelfCancel(canSelfCancel)
                .canPayShare(canPayShare)
                .manageUrl(canManage && bookingItemId != null
                        ? sessionUrl
                        : null)
                .sessionUrl(sessionUrl)
                .rebookUrl(row.getCourtId() != null ? "/courts/" + row.getCourtId() : null)
                .depositPaymentUrl(row.getDepositPaymentUrl())
                .build();
    }

    private boolean matchTab(String status, String tab) {
        if (tab == null || tab.isBlank() || "ALL".equalsIgnoreCase(tab)) return true;
        return status != null && status.equalsIgnoreCase(tab);
    }

    private String mapStatus(String rawStatus, OffsetDateTime endTime, OffsetDateTime now) {
        if ("CANCELLED".equalsIgnoreCase(rawStatus)) return "CANCELLED";
        if (endTime != null && endTime.isBefore(now)) return "COMPLETED";
        if ("CONFIRMED".equalsIgnoreCase(rawStatus) || "PARTIAL".equalsIgnoreCase(rawStatus)) return "CONFIRMED";
        return rawStatus == null ? "PENDING" : rawStatus.toUpperCase();
    }

    private String resolveDisplayStatus(
            MyBookingProjection row,
            BookingInviteEntity currentParticipation,
            boolean isRepresentative,
            OffsetDateTime now
    ) {
        if (!isRepresentative && currentParticipation != null) {
            return switch (currentParticipation.getStatus()) {
                case PENDING -> "PENDING";
                case DECLINED -> "REJECTED";
                case CANCELLED, EXPIRED -> "CANCELLED";
                case ACCEPTED -> mapStatus(row.getStatus(), row.getEndTime(), now);
            };
        }

        return mapStatus(row.getStatus(), row.getEndTime(), now);
    }

    private String resolveDisplayPaymentStatus(
            MyBookingProjection row,
            BookingInviteEntity currentParticipation,
            boolean isRepresentative
    ) {
        if (!isRepresentative && currentParticipation != null && currentParticipation.getSharePaymentStatus() != null) {
            return currentParticipation.getSharePaymentStatus().name();
        }

        return row.getPaymentStatus();
    }

    private boolean canParticipantCancel(BookingInviteEntity invite) {
        if (invite.getSharePaymentStatus() == PaymentStatus.PAID) {
            return false;
        }

        return (invite.getSource() == BookingParticipantSource.PUBLIC_JOIN
                && invite.getStatus() == BookingInviteStatus.PENDING)
                || (invite.getSource() == BookingParticipantSource.HOST_INVITED
                && invite.getStatus() == BookingInviteStatus.ACCEPTED);
    }

    private boolean canParticipantPayShare(BookingInviteEntity invite) {
        return invite.getStatus() == BookingInviteStatus.ACCEPTED
                && invite.getSharePaymentStatus() != PaymentStatus.PAID
                && invite.getSharePaymentStatus() != PaymentStatus.CANCELLED;
    }

    private String toBusinessStatus(BookingInviteStatus status) {
        if (status == null) {
            return null;
        }

        return switch (status) {
            case PENDING -> "PENDING";
            case ACCEPTED -> "CONFIRMED";
            case DECLINED -> "REJECTED";
            case CANCELLED, EXPIRED -> "CANCELLED";
        };
    }

    private boolean isDepositExpired(OffsetDateTime depositExpiredAt, OffsetDateTime now) {
        return depositExpiredAt != null && now.isAfter(depositExpiredAt);
    }

    private boolean isPayablePaymentStatus(String paymentStatus) {
        if (paymentStatus == null) return true;

        return PaymentStatus.UNPAID.name().equalsIgnoreCase(paymentStatus)
                || PaymentStatus.PENDING.name().equalsIgnoreCase(paymentStatus)
                || PaymentStatus.FAILED.name().equalsIgnoreCase(paymentStatus)
                || PaymentStatus.CANCELLED.name().equalsIgnoreCase(paymentStatus);
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
