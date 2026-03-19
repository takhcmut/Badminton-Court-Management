package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.response.booking.BookingItemOwnerView;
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
                        .itemId(row.getItemId())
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

        return GetCourtBookingItemsResponse.builder()
                .success(true)
                .courtId(courtId)
                .courtName(courtName)
                .items(items)
                .build();
    }
}