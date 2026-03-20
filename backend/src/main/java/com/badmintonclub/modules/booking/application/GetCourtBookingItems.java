package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.response.booking.BookingItemOwnerView;
import com.badmintonclub.common.response.booking.BookingItemsStatsResponse;
import com.badmintonclub.common.response.booking.GetCourtBookingItemsResponse;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.BookingItemOwnerProjection;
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
            BookingStatus status,
            OffsetDateTime from,
            OffsetDateTime to
    ) {
        String courtName = courtRepository.findById(courtId)
                .map(c -> c.getName())
                .orElseThrow(() -> new IllegalArgumentException("Court not found: " + courtId));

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
}