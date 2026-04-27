package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import com.badmintonclub.common.response.booking.BookingItemOwnerView;
import com.badmintonclub.common.response.booking.BookingItemsStatsResponse;
import com.badmintonclub.common.response.booking.GetCourtBookingItemsResponse;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.BookingItemOwnerProjection;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetCourtBookingItems {

    private final BookingItemRepository bookingItemRepository;
    private final CourtRepository courtRepository;

    @Transactional(readOnly = true)
    public GetCourtBookingItemsResponse execute(
            UUID courtId,
            UUID currentUserId,
            BookingStatus status,
            OffsetDateTime from,
            OffsetDateTime to
    ) {
        Court court = courtRepository.findById(courtId)
                .orElseThrow(() -> new IllegalArgumentException("Court not found: " + courtId));
        assertCanViewCourtBookings(court, currentUserId);
        String courtName = court.getName();

        List<BookingItemOwnerProjection> rows = bookingItemRepository.findOwnerItemsByCourtId(
                courtId,
                status,
                from,
                to
        );

        List<BookingItemOwnerView> items = rows.stream()
                .map(row -> BookingItemOwnerView.builder()
                        .bookingItemId(row.getItemId())
                        .bookingOrderId(row.getBookingOrderId())
                        .courtId(row.getCourtId())
                        .courtName(row.getCourtName())
                        .customerName(row.getCustomerName())
                        .isGuest(row.getIsGuest())
                        .guestName(row.getGuestName())
                        .guestPhone(row.getGuestPhone())
                        .startTime(row.getStartTime())
                        .endTime(row.getEndTime())
                        .price(row.getPrice())
                        .status(row.getStatus())
                        .approvedBy(row.getApprovedBy())
                        .approvedAt(row.getApprovedAt())
                        .cancelledAt(row.getCancelledAt())
                        .cancellationReason(row.getCancellationReason())
                        .build())
                .toList();

        int total = items.size();
        int pending = (int) items.stream()
                .filter(x -> "PENDING".equals(x.status()))
                .count();
        int active = (int) items.stream()
                .filter(x -> "CHECKED_IN".equals(x.status()) || "IN_PROGRESS".equals(x.status()))
                .count();
        int completed = (int) items.stream()
                .filter(x -> "COMPLETED".equals(x.status()))
                .count();

        String bookingDate = items.stream()
                .map(BookingItemOwnerView::startTime)
                .filter(java.util.Objects::nonNull)
                .sorted()
                .findFirst()
                .map(start -> DateTimeFormatter
                        .ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH)
                        .withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
                        .format(start))
                .orElse("Today");

        return GetCourtBookingItemsResponse.builder()
                .courtId(courtId)
                .courtName(courtName)
                .bookingDate(bookingDate)
                .stats(BookingItemsStatsResponse.builder()
                        .total(total)
                        .pending(pending)
                        .active(active)
                        .completed(completed)
                        .build())
                .items(items)
                .build();
    }

    private void assertCanViewCourtBookings(Court court, UUID currentUserId) {
        if (hasRole("ROLE_ADMIN") || hasRole("ROLE_STAFF")) {
            return;
        }
        if (court.getOwnerUserId() != null && court.getOwnerUserId().equals(currentUserId)) {
            return;
        }
        throw new AccessDeniedException("You do not have permission to view bookings for this court");
    }

    private boolean hasRole(String role) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }
}
