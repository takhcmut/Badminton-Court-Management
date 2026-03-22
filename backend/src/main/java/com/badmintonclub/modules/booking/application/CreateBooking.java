package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.booking.CreateBookingItemRequest;
import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.booking.BookingOrderResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.dto.BookingOrderCreatedEvent;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.domain.model.TimeRange;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.mapper.BookingMapper;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateBooking {

    private final BookingOrderRepository bookingOrderRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final UserRepository userRepository;
    private final CourtRepository courtRepository;
    private final BookingMapper bookingMapper;
    private final DomainEventBus domainEventBus;

    private static final Set<BookingStatus> ALLOWED_STATUSES = Set.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            BookingStatus.IN_PLAY
    );

    @Transactional
    public BookingOrderResponse execute(CreateBookingRequest req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BadRequestException("INVALID_TIME_RANGE", "Items must not be empty");
        }

        // lock theo court để chặn race condition
        Court court = courtRepository.findByIdForUpdate(req.getCourtId())
                .orElseThrow(() -> new NotFoundException("COURT_NOT_FOUND", "Court does not exist"));

        UserEntity user = null;
        if (!Boolean.TRUE.equals(req.getIsGuest())) {
            user = userRepository.findById(req.getBookedByUserId())
                    .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User does not exist"));
        }

        List<CreateBookingItemRequest> requestItems = new ArrayList<>(req.getItems());
        requestItems.sort(Comparator
                .comparing(CreateBookingItemRequest::getStartTime)
                .thenComparing(CreateBookingItemRequest::getEndTime));

        if (!validateTimeRange(requestItems)) {
            throw new BadRequestException("INVALID_TIME_RANGE", "Time range is invalid");
        }

        OffsetDateTime minTime = requestItems.stream()
                .map(CreateBookingItemRequest::getStartTime)
                .min(OffsetDateTime::compareTo)
                .orElseThrow(() -> new BadRequestException("INVALID_TIME_RANGE", "Items must not be empty"));

        OffsetDateTime maxTime = requestItems.stream()
                .map(CreateBookingItemRequest::getEndTime)
                .max(OffsetDateTime::compareTo)
                .orElseThrow(() -> new BadRequestException("INVALID_TIME_RANGE", "Items must not be empty"));

        List<BookingItemEntity> existingItems = bookingOrderRepository.getBookingByTimeAndStatusAndCourtId(
                req.getCourtId(),
                minTime,
                maxTime,
                ALLOWED_STATUSES
        );

        List<CreateBookingItemRequest> acceptedItems = new ArrayList<>();
        List<ConflictSlotDto> conflictedItems = new ArrayList<>();

        for (CreateBookingItemRequest requestItem : requestItems) {
            BookingItemEntity overlapped = findFirstOverlap(requestItem, existingItems);

            if (overlapped == null) {
                acceptedItems.add(requestItem);
                continue;
            }

            conflictedItems.add(new ConflictSlotDto(
                    requestItem.getStartTime(),
                    requestItem.getEndTime(),
                    overlapped.getStartTime(),
                    overlapped.getEndTime()
            ));
        }

        if (acceptedItems.isEmpty()) {
            throw new ConflictException(
                    "BOOKING_CONFLICT",
                    "All selected slots are no longer available",
                    java.util.Map.of("conflictedItems", conflictedItems)
            );
        }

        BookingOrderEntity order = BookingOrderEntity.builder()
                .bookedByUser(user)
                .guestName(Boolean.TRUE.equals(req.getIsGuest()) ? req.getGuestName() : null)
                .guestPhone(Boolean.TRUE.equals(req.getIsGuest()) ? req.getGuestPhone() : null)
                .isGuest(req.getIsGuest())
                .note(req.getNote())
                .build();

        for (CreateBookingItemRequest item : acceptedItems) {
            BookingItemEntity bookingItem = BookingItemEntity.builder()
                    .court(court)
                    .startTime(item.getStartTime())
                    .endTime(item.getEndTime())
                    .price(item.getPrice())
                    .build();

            order.addItem(bookingItem);
        }

        BookingOrderEntity savedOrder = bookingOrderRepository.save(order);

        if (savedOrder == null) {
            throw new ConflictException("INVALID_BOOKING_REQUEST", "Request cannot execute correctly");
        }

        if (!Boolean.TRUE.equals(req.getIsGuest()) && user != null) {
            BookingParticipantEntity host = BookingParticipantEntity.builder()
                    .bookingOrder(savedOrder)
                    .user(user)
                    .isHost(true)
                    .build();
            bookingParticipantRepository.save(host);
        }

        domainEventBus.publish(new BookingOrderCreatedEvent(
                savedOrder.getId(),
                court.getId(),
                Optional.ofNullable(user).map(UserEntity::getId).orElse(null),
                OffsetDateTime.now()
        ));

        return bookingMapper.toOrderResponse(savedOrder);
    }

    private BookingItemEntity findFirstOverlap(
            CreateBookingItemRequest requestItem,
            List<BookingItemEntity> existingItems
    ) {
        for (BookingItemEntity existing : existingItems) {
            if (isOverlap(requestItem.getStartTime(), requestItem.getEndTime(),
                    existing.getStartTime(), existing.getEndTime())) {
                return existing;
            }
        }
        return null;
    }

    private boolean isOverlap(
            OffsetDateTime start1,
            OffsetDateTime end1,
            OffsetDateTime start2,
            OffsetDateTime end2
    ) {
        return start1.isBefore(end2) && end1.isAfter(start2);
    }

    private boolean validateTimeRange(List<? extends TimeRange> items) {
        for (TimeRange item : items) {
            if (item.getStartTime() == null || item.getEndTime() == null) {
                return false;
            }
            if (!item.getStartTime().isBefore(item.getEndTime())) {
                return false;
            }
        }

        for (int i = 1; i < items.size(); i++) {
            if (items.get(i).getStartTime().isBefore(items.get(i - 1).getEndTime())) {
                return false;
            }
        }
        return true;
    }

    public record ConflictSlotDto(
            OffsetDateTime requestedStartTime,
            OffsetDateTime requestedEndTime,
            OffsetDateTime conflictingStartTime,
            OffsetDateTime conflictingEndTime
    ) {}
}