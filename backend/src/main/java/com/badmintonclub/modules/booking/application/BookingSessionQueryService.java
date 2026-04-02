package com.badmintonclub.modules.booking.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingSessionQueryService {

    private static final List<BookingInviteStatus> ACTIVE_REQUEST_STATUSES = List.of(
            BookingInviteStatus.PENDING,
            BookingInviteStatus.ACCEPTED
    );

    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    @Transactional(readOnly = true)
    public Map<String, Object> getSessionDetails(UUID bookingItemId, UUID actorUserId) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(bookingItemId)
                .orElse(null);

        UUID representativeUserId = representative != null && representative.getRepresentativeUser() != null
                ? representative.getRepresentativeUser().getId()
                : null;

        boolean canManage = actorUserId != null && actorUserId.equals(representativeUserId);

        List<BookingParticipantEntity> hostParticipants = bookingParticipantRepository
                .findByBookingItemIdAndIsHostTrueAndCancelledAtIsNull(bookingItemId);

        List<BookingInviteEntity> inviteRows = bookingInviteRepository
                .findByBookingItemIdAndCancelledAtIsNullOrderByCreatedAtAsc(bookingItemId);

        BookingInviteEntity currentUserInvite = actorUserId == null
                ? null
                : bookingInviteRepository
                        .findFirstByBookingItemIdAndInvitedUserIdOrderByCreatedAtDesc(bookingItemId, actorUserId)
                        .orElse(null);

        BookingInviteEntity currentUserActiveInvite = actorUserId == null
                ? null
                : bookingInviteRepository
                        .findFirstByBookingItemIdAndInvitedUserIdAndStatusInAndCancelledAtIsNullOrderByCreatedAtDesc(
                                bookingItemId,
                                actorUserId,
                                ACTIVE_REQUEST_STATUSES
                        )
                        .orElse(null);

        boolean hasActiveParticipant = actorUserId != null
                && bookingParticipantRepository.existsByBookingItemIdAndUserIdAndCancelledAtIsNull(bookingItemId, actorUserId);

        boolean canView = canManage
                || hasActiveParticipant
                || currentUserInvite != null
                || Boolean.TRUE.equals(item.getFindPlayerPublished());

        if (!canView) {
            throw new ForbiddenException("FORBIDDEN_SESSION_VIEW", "You cannot view this session");
        }

        long confirmedCount = paymentCheckinEligibilityService.countConfirmedParticipants(bookingItemId);
        long confirmedPaidCount = paymentCheckinEligibilityService.countConfirmedPaidParticipants(bookingItemId);
        long securedBookingCount = paymentCheckinEligibilityService.countSecuredBookingParticipants(bookingItemId);
        long pendingRequestCount = bookingInviteRepository.countByBookingItemIdAndStatusAndCancelledAtIsNull(
                bookingItemId,
                BookingInviteStatus.PENDING
        );
        int targetPlayerCount = item.getTargetPlayerCount() == null ? 0 : item.getTargetPlayerCount();
        long availableSlots = Math.max(targetPlayerCount - confirmedCount, 0);

        List<Map<String, Object>> roster = new ArrayList<>();
        for (BookingParticipantEntity host : hostParticipants) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userId", host.getUser() != null ? host.getUser().getId() : null);
            row.put("fullName", host.getUser() != null ? host.getUser().getFullName() : null);
            row.put("email", host.getUser() != null ? host.getUser().getEmail() : null);
            row.put("phone", host.getUser() != null ? host.getUser().getPhone() : null);
            row.put("isHost", host.isHost());
            row.put("source", "HOST");
            row.put("status", "CONFIRMED");
            row.put("paymentStatus", paymentCheckinEligibilityService.hasPaidDeposit(bookingItemId) ? "PAID" : "UNPAID");
            roster.add(row);
        }

        List<Map<String, Object>> participations = inviteRows.stream()
                .map(inv -> toParticipationRow(inv, canManage, actorUserId))
                .sorted(Comparator
                        .comparing((Map<String, Object> row) -> (String) row.get("status"))
                        .thenComparing(row -> String.valueOf(row.get("source")))
                        .thenComparing(row -> String.valueOf(row.get("fullName"))))
                .toList();

        inviteRows.stream()
                .filter(inv -> inv.getStatus() == BookingInviteStatus.ACCEPTED)
                .forEach(inv -> roster.add(toRosterRow(inv)));

        Map<String, Object> currentUserParticipation = currentUserInvite != null
                ? toCurrentUserParticipation(currentUserInvite)
                : null;

        boolean canRequestToJoin = Boolean.TRUE.equals(item.getFindPlayerPublished())
                && !canManage
                && currentUserActiveInvite == null
                && !hasActiveParticipant;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("bookingItemId", item.getId());
        result.put("bookingOrderId", item.getBookingOrder() != null ? item.getBookingOrder().getId() : null);
        result.put("venueName", item.getCourt() != null ? item.getCourt().getName() : null);
        result.put("venueAddress", item.getCourt() != null ? item.getCourt().getAddressLine() : null);
        result.put("startTime", item.getStartTime());
        result.put("endTime", item.getEndTime());
        result.put("totalPrice", item.getPrice());
        result.put("shareAmount", item.getShareAmount());
        result.put("description", item.getNote());
        result.put("status", item.getStatus() != null ? item.getStatus().name() : null);
        result.put("targetPlayerCount", item.getTargetPlayerCount());
        result.put("playerCountLocked", item.getPlayerCountLocked());
        result.put("participantCount", confirmedCount);
        result.put("confirmedCount", confirmedCount);
        result.put("confirmedPaidCount", confirmedPaidCount);
        result.put("securedBookingCount", securedBookingCount);
        result.put("pendingInviteCount", pendingRequestCount);
        result.put("pendingRequestCount", pendingRequestCount);
        result.put("availableSlots", availableSlots);
        result.put("representativeUserId", representativeUserId);
        result.put("representativeName", representative != null && representative.getRepresentativeUser() != null
                ? representative.getRepresentativeUser().getFullName()
                : null);
        result.put("canManage", canManage);
        result.put("canInvite", canManage && Boolean.TRUE.equals(item.getPlayerCountLocked()));
        result.put("canPublish", canManage);
        result.put("canRequestToJoin", canRequestToJoin);
        result.put("isPublished", item.getFindPlayerPublished());
        result.put("publishedAt", item.getFindPlayerPublishedAt());
        result.put("currentUserParticipation", currentUserParticipation);
        result.put("roster", roster);
        result.put("participations", participations);

        return result;
    }

    private Map<String, Object> toRosterRow(BookingInviteEntity invite) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("participationId", invite.getId());
        row.put("userId", invite.getInvitedUser() != null ? invite.getInvitedUser().getId() : null);
        row.put("fullName", invite.getInvitedUser() != null ? invite.getInvitedUser().getFullName() : null);
        row.put("email", invite.getInvitedUser() != null ? invite.getInvitedUser().getEmail() : null);
        row.put("phone", invite.getInvitedUser() != null ? invite.getInvitedUser().getPhone() : null);
        row.put("source", invite.getSource() != null ? invite.getSource().name() : null);
        row.put("status", "CONFIRMED");
        row.put("paymentStatus", invite.getSharePaymentStatus() != null ? invite.getSharePaymentStatus().name() : PaymentStatus.UNPAID.name());
        row.put("isHost", false);
        return row;
    }

    private Map<String, Object> toParticipationRow(BookingInviteEntity invite, boolean canManage, UUID actorUserId) {
        boolean isCurrentUser = actorUserId != null
                && invite.getInvitedUser() != null
                && actorUserId.equals(invite.getInvitedUser().getId());
        boolean canAcceptInvite = isCurrentUser
                && invite.getSource() == BookingParticipantSource.HOST_INVITED
                && invite.getStatus() == BookingInviteStatus.PENDING;

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("participationId", invite.getId());
        row.put("userId", invite.getInvitedUser() != null ? invite.getInvitedUser().getId() : null);
        row.put("fullName", invite.getInvitedUser() != null ? invite.getInvitedUser().getFullName() : null);
        row.put("email", invite.getInvitedUser() != null ? invite.getInvitedUser().getEmail() : null);
        row.put("phone", invite.getInvitedUser() != null ? invite.getInvitedUser().getPhone() : null);
        row.put("source", invite.getSource() != null ? invite.getSource().name() : null);
        row.put("status", toBusinessStatus(invite.getStatus()));
        row.put("rawStatus", invite.getStatus() != null ? invite.getStatus().name() : null);
        row.put("paymentStatus", invite.getSharePaymentStatus() != null ? invite.getSharePaymentStatus().name() : PaymentStatus.UNPAID.name());
        row.put("paymentDueAt", invite.getPaymentDueAt());
        row.put("message", invite.getMessage());
        row.put("acceptedAt", invite.getAcceptedAt());
        row.put("declinedAt", invite.getDeclinedAt());
        row.put("cancelledAt", invite.getCancelledAt());
        row.put("rejectionReason", invite.getRejectionReason());
        row.put("cancellationReason", invite.getCancellationReason());
        row.put("canConfirm", canManage
                && invite.getSource() == BookingParticipantSource.PUBLIC_JOIN
                && invite.getStatus() == BookingInviteStatus.PENDING);
        row.put("canReject", canManage
                && invite.getSource() == BookingParticipantSource.PUBLIC_JOIN
                && invite.getStatus() == BookingInviteStatus.PENDING);
        row.put("canCancel", canManage && canHostCancel(invite));
        row.put("canAcceptInvite", canAcceptInvite);
        row.put("canSelfReject", canAcceptInvite);
        row.put("canSelfCancel", isCurrentUser && canParticipantCancel(invite));
        row.put("canPayShare", isCurrentUser && canParticipantPayShare(invite));
        return row;
    }

    private Map<String, Object> toCurrentUserParticipation(BookingInviteEntity invite) {
        Map<String, Object> row = new LinkedHashMap<>();
        boolean canAcceptInvite = invite.getSource() == BookingParticipantSource.HOST_INVITED
                && invite.getStatus() == BookingInviteStatus.PENDING;
        boolean canSelfReject = canAcceptInvite;
        boolean canSelfCancel = canParticipantCancel(invite);
        boolean canPayShare = canParticipantPayShare(invite);

        row.put("participationId", invite.getId());
        row.put("source", invite.getSource() != null ? invite.getSource().name() : null);
        row.put("status", toBusinessStatus(invite.getStatus()));
        row.put("rawStatus", invite.getStatus() != null ? invite.getStatus().name() : null);
        row.put("paymentStatus", invite.getSharePaymentStatus() != null ? invite.getSharePaymentStatus().name() : PaymentStatus.UNPAID.name());
        row.put("paymentDueAt", invite.getPaymentDueAt());
        row.put("canAcceptInvite", canAcceptInvite);
        row.put("canSelfReject", canSelfReject);
        row.put("canSelfCancel", canSelfCancel);
        row.put("canPayShare", canPayShare);
        return row;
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

    private boolean canHostCancel(BookingInviteEntity invite) {
        if (invite.getSharePaymentStatus() == PaymentStatus.PAID) {
            return false;
        }

        if (invite.getSource() == BookingParticipantSource.HOST_INVITED) {
            return invite.getStatus() == BookingInviteStatus.PENDING
                    || invite.getStatus() == BookingInviteStatus.ACCEPTED;
        }

        return invite.getSource() == BookingParticipantSource.PUBLIC_JOIN
                && invite.getStatus() == BookingInviteStatus.ACCEPTED;
    }

    private String toBusinessStatus(BookingInviteStatus status) {
        if (status == null) {
            return "UNKNOWN";
        }

        return switch (status) {
            case PENDING -> "PENDING";
            case ACCEPTED -> "CONFIRMED";
            case DECLINED -> "REJECTED";
            case CANCELLED, EXPIRED -> "CANCELED";
        };
    }
}
