package com.badmintonclub.modules.booking.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FindPlayerSessions {

    private static final List<BookingInviteStatus> ACTIVE_REQUEST_STATUSES = List.of(
            BookingInviteStatus.PENDING,
            BookingInviteStatus.ACCEPTED
    );

    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    @Transactional(readOnly = true)
    public Map<String, Object> execute(
            UUID currentUserId,
            String keyword,
            String district,
            LocalDate fromDate,
            LocalDate toDate,
            Integer page,
            Integer size
    ) {
        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size <= 0 ? 12 : Math.min(size, 50);

        List<BookingItemEntity> items = bookingItemRepository.findPublishedFutureItems(
                OffsetDateTime.now(),
                List.of(com.badmintonclub.modules.booking.domain.model.BookingStatus.CONFIRMED)
        ).stream()
                .filter(item -> matchesKeyword(item, keyword))
                .filter(item -> matchesDistrict(item, district))
                .filter(item -> matchesDate(item, fromDate, toDate))
                .toList();

        int total = items.size();
        int fromIndex = Math.min(safePage * safeSize, total);
        int toIndex = Math.min(fromIndex + safeSize, total);

        List<Map<String, Object>> sessionItems = items.subList(fromIndex, toIndex).stream()
                .map(item -> toSessionCard(item, currentUserId))
                .toList();

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("items", sessionItems);
        details.put("page", safePage + 1);
        details.put("size", safeSize);
        details.put("total", total);
        return details;
    }

    private Map<String, Object> toSessionCard(BookingItemEntity item, UUID currentUserId) {
        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(item.getId())
                .orElse(null);

        long confirmedCount = paymentCheckinEligibilityService.countConfirmedParticipants(item.getId());
        long securedBookingCount = paymentCheckinEligibilityService.countSecuredBookingParticipants(item.getId());
        int targetPlayerCount = item.getTargetPlayerCount() == null ? 0 : item.getTargetPlayerCount();
        long openSlots = Math.max(targetPlayerCount - confirmedCount, 0);

        BookingInviteEntity myParticipation = currentUserId == null
                ? null
                : bookingInviteRepository
                        .findFirstByBookingItemIdAndInvitedUserIdOrderByCreatedAtDesc(item.getId(), currentUserId)
                        .orElse(null);

        BookingInviteEntity myActiveParticipation = currentUserId == null
                ? null
                : bookingInviteRepository
                        .findFirstByBookingItemIdAndInvitedUserIdAndStatusInAndCancelledAtIsNullOrderByCreatedAtDesc(
                                item.getId(),
                                currentUserId,
                                ACTIVE_REQUEST_STATUSES
                        )
                        .orElse(null);

        boolean isRepresentative = currentUserId != null
                && representative != null
                && representative.getRepresentativeUser() != null
                && currentUserId.equals(representative.getRepresentativeUser().getId());

        boolean isActiveParticipant = currentUserId != null
                && bookingParticipantRepository.existsByBookingItemIdAndUserIdAndCancelledAtIsNull(item.getId(), currentUserId);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("bookingItemId", item.getId());
        row.put("title", item.getCourt() != null ? item.getCourt().getName() + " Session" : "Open Session");
        row.put("hostName", representative != null && representative.getRepresentativeUser() != null
                ? representative.getRepresentativeUser().getFullName()
                : "Host");
        row.put("description", item.getNote());
        row.put("venue", item.getCourt() != null ? item.getCourt().getName() : null);
        row.put("district", item.getCourt() != null ? item.getCourt().getDistrict() : null);
        row.put("city", item.getCourt() != null ? item.getCourt().getCity() : null);
        row.put("date", item.getStartTime());
        row.put("startTime", item.getStartTime());
        row.put("endTime", item.getEndTime());
        row.put("shareAmount", item.getShareAmount());
        row.put("totalPrice", item.getPrice());
        row.put("targetPlayerCount", targetPlayerCount);
        row.put("confirmedCount", confirmedCount);
        row.put("securedBookingCount", securedBookingCount);
        row.put("openSlots", openSlots);
        row.put("isPublished", item.getFindPlayerPublished());
        row.put("myParticipation", toMyParticipationRow(myParticipation));
        row.put("canRequestToJoin", !isRepresentative && !isActiveParticipant && myActiveParticipation == null);
        return row;
    }

    private Map<String, Object> toMyParticipationRow(BookingInviteEntity invite) {
        if (invite == null) {
            return null;
        }

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("participationId", invite.getId());
        row.put("source", invite.getSource() != null ? invite.getSource().name() : null);
        row.put("status", mapStatus(invite.getStatus()));
        row.put("paymentStatus", invite.getSharePaymentStatus() != null ? invite.getSharePaymentStatus().name() : PaymentStatus.UNPAID.name());
        row.put("paymentDueAt", invite.getPaymentDueAt());
        return row;
    }

    private boolean matchesKeyword(BookingItemEntity item, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }

        String normalizedKeyword = keyword.trim().toLowerCase(Locale.ROOT);
        String haystack = String.join(
                " ",
                safe(item.getCourt() != null ? item.getCourt().getName() : null),
                safe(item.getCourt() != null ? item.getCourt().getAddressLine() : null),
                safe(item.getCourt() != null ? item.getCourt().getDistrict() : null),
                safe(item.getNote())
        ).toLowerCase(Locale.ROOT);

        return haystack.contains(normalizedKeyword);
    }

    private boolean matchesDistrict(BookingItemEntity item, String district) {
        if (district == null || district.isBlank() || "all".equalsIgnoreCase(district)) {
            return true;
        }

        return district.equalsIgnoreCase(item.getCourt() != null ? item.getCourt().getDistrict() : null);
    }

    private boolean matchesDate(BookingItemEntity item, LocalDate fromDate, LocalDate toDate) {
        if (item.getStartTime() == null) {
            return false;
        }

        LocalDate itemDate = item.getStartTime().toLocalDate();

        if (fromDate != null && itemDate.isBefore(fromDate)) {
            return false;
        }

        if (toDate != null && itemDate.isAfter(toDate)) {
            return false;
        }

        return true;
    }

    private String mapStatus(BookingInviteStatus status) {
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

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
