package com.badmintonclub.modules.booking.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.mapper.BookingMapper;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.loyalty.application.MembershipService;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateBooking {

    private final BookingOrderRepository bookingOrderRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final UserRepository userRepository;
    private final CourtRepository courtRepository;
    private final BookingMapper bookingMapper;
    private final DomainEventBus domainEventBus;
    private final BookingBlockingService bookingBlockingService;
    private final MembershipService membershipService;

    private static final Set<BookingStatus> ALLOWED_STATUSES = Set.of(
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN,
            BookingStatus.IN_PLAY
    );

    @Transactional
    public BookingOrderResponse execute(CreateBookingRequest req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BadRequestException("INVALID_TIME_RANGE", "Items must not be empty");
        }

        List<CreateBookingItemRequest> requestItems = new ArrayList<>(req.getItems());
        requestItems.sort(Comparator
                .comparing(CreateBookingItemRequest::getStartTime)
                .thenComparing(CreateBookingItemRequest::getEndTime));

        if (!validateTimeRange(requestItems)) {
            throw new BadRequestException("INVALID_TIME_RANGE", "Time range is invalid");
        }

        OffsetDateTime now = OffsetDateTime.now();
        validateNotInPast(requestItems, now);

        UserEntity user = null;
        if (!Boolean.TRUE.equals(req.getIsGuest())) {
            user = userRepository.findById(req.getBookedByUserId())
                    .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User does not exist"));
        }

        OffsetDateTime minTime = requestItems.get(0).getStartTime();
        OffsetDateTime maxTime = requestItems.get(requestItems.size() - 1).getEndTime();

        Court court = courtRepository.findById(req.getCourtId())
                .orElseThrow(() -> new NotFoundException("COURT_NOT_FOUND", "Court does not exist"));

        List<BookingItemEntity> existingItems = bookingOrderRepository.getBookingByTimeAndStatusAndCourtId(
                req.getCourtId(),
                minTime,
                maxTime,
                ALLOWED_STATUSES
        );

        List<BookingItemEntity> blockingItems = new ArrayList<>(bookingBlockingService.filterBlocking(existingItems));

        blockingItems.sort(Comparator
                .comparing(BookingItemEntity::getStartTime)
                .thenComparing(BookingItemEntity::getEndTime));

        ConflictCheckResult conflictCheck = hasConflict(requestItems, blockingItems);
        List<CreateBookingItemRequest> acceptedItems = conflictCheck.acceptedItems();
        List<ConflictSlotDto> conflictedItems = conflictCheck.conflictedItems();

        if (acceptedItems.isEmpty()) {
            throw new ConflictException(
                    "BOOKING_CONFLICT",
                    "All selected slots are no longer available",
                    Map.of("conflictedItems", conflictedItems)
            );
        }

        int discountPercent = user == null ? 0 : membershipService.getCourtBookingDiscountPercent(user.getId());

        BookingOrderEntity order = BookingOrderEntity.builder()
                .bookedByUser(user)
                .guestName(Boolean.TRUE.equals(req.getIsGuest()) ? req.getGuestName() : null)
                .guestPhone(Boolean.TRUE.equals(req.getIsGuest()) ? req.getGuestPhone() : null)
                .isGuest(req.getIsGuest())
                .note(req.getNote())
                .totalPrice(
                        acceptedItems.stream()
                                .map(item -> applyDiscount(item.getPrice(), discountPercent))
                                .filter(p -> p != null)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)
                )
                .build();

        for (CreateBookingItemRequest item : acceptedItems) {
            BookingItemEntity bookingItem = BookingItemEntity.builder()
                    .court(court)
                    .startTime(item.getStartTime())
                    .endTime(item.getEndTime())
                    .price(applyDiscount(item.getPrice(), discountPercent))
                    .build();

            order.addItem(bookingItem);
        }

        BookingOrderEntity savedOrder = bookingOrderRepository.save(order);

        if (savedOrder == null) {
            throw new ConflictException("INVALID_BOOKING_REQUEST", "Request cannot execute correctly");
        }

        if (!Boolean.TRUE.equals(req.getIsGuest()) && user != null) {
            for (BookingItemEntity item : savedOrder.getItems()) {
                BookingParticipantEntity host = BookingParticipantEntity.builder()
                        .bookingItem(item)
                        .user(user)
                        .isHost(true)
                        .build();
                bookingParticipantRepository.save(host);

                BookingItemRepresentativeEntity representative = BookingItemRepresentativeEntity.builder()
                        .bookingItem(item)
                        .representativeUser(user)
                        .note("AUTO_CREATED_WHEN_BOOKING_CREATED")
                        .build();
                bookingItemRepresentativeRepository.save(representative);
            }
        }

        domainEventBus.publish(new BookingOrderCreatedEvent(
                savedOrder.getId(),
                court.getId(),
                Optional.ofNullable(user).map(UserEntity::getId).orElse(null),
                OffsetDateTime.now()
        ));

        return bookingMapper.toOrderResponse(savedOrder);
    }

    private ConflictCheckResult hasConflict(
            List<CreateBookingItemRequest> requestItems,
            List<BookingItemEntity> existingItems
    ) {
        List<CreateBookingItemRequest> acceptedItems = new ArrayList<>();
        List<ConflictSlotDto> conflictedItems = new ArrayList<>();

        int i = 0;
        int j = 0;

        while (i < requestItems.size()) {
            CreateBookingItemRequest request = requestItems.get(i);

            while (j < existingItems.size()
                    && !existingItems.get(j).getEndTime().isAfter(request.getStartTime())) {
                j++;
            }

            if (j < existingItems.size() && isOverlap(
                    request.getStartTime(),
                    request.getEndTime(),
                    existingItems.get(j).getStartTime(),
                    existingItems.get(j).getEndTime()
            )) {
                BookingItemEntity conflict = existingItems.get(j);

                conflictedItems.add(new ConflictSlotDto(
                        request.getStartTime(),
                        request.getEndTime(),
                        conflict.getStartTime(),
                        conflict.getEndTime()
                ));
            } else {
                acceptedItems.add(request);
            }

            i++;
        }

        return new ConflictCheckResult(acceptedItems, conflictedItems);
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

    private void validateNotInPast(List<CreateBookingItemRequest> items, OffsetDateTime now) {
        for (CreateBookingItemRequest item : items) {
            if (item.getStartTime() == null || item.getEndTime() == null) {
                throw new BadRequestException(
                        "INVALID_TIME_RANGE",
                        "Start time and end time must not be null"
                );
            }

            if (!item.getStartTime().isAfter(now)) {
                throw new BadRequestException(
                        "BOOKING_TIME_IN_PAST",
                        "Cannot create booking for a slot that has already started or is in the past"
                );
            }
        }
    }

    private BigDecimal applyDiscount(BigDecimal price, int discountPercent) {
        BigDecimal safePrice = price == null ? BigDecimal.ZERO : price;
        if (discountPercent <= 0) {
            return safePrice;
        }
        BigDecimal multiplier = BigDecimal.valueOf(100L - discountPercent)
                .divide(BigDecimal.valueOf(100L), 4, RoundingMode.HALF_UP);
        return safePrice.multiply(multiplier).setScale(0, RoundingMode.HALF_UP);
    }

    public record ConflictSlotDto(
            OffsetDateTime requestedStartTime,
            OffsetDateTime requestedEndTime,
            OffsetDateTime conflictingStartTime,
            OffsetDateTime conflictingEndTime
    ) {
    }

    public record ConflictCheckResult(
            List<CreateBookingItemRequest> acceptedItems,
            List<ConflictSlotDto> conflictedItems
    ) {
        public boolean hasConflict() {
            return !conflictedItems.isEmpty();
        }
    }
}
