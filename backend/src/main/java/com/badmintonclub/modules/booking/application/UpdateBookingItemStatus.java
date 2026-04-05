package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.booking.UpdateBookingItemStatusRequest;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.dto.BookingItemStatusChangedEvent;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UpdateBookingItemStatus {

    private static final long CHECK_IN_BEFORE_MINUTES = 15;
    private static final long CHECK_IN_AFTER_MINUTES = 15;
    private static final long CHECK_OUT_BEFORE_MINUTES = 15;
    private static final long CHECK_OUT_AFTER_MINUTES = 15;

    private final BookingItemRepository bookingItemRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;
    private final CourtStaffAssignmentRepository courtStaffAssignmentRepository;

    @Transactional
    public void execute(UUID bookingItemId, UUID currentUserId, UpdateBookingItemStatusRequest request) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException(
                        "BOOKING_ITEM_NOT_FOUND",
                        "Booking item does not exist"
                ));

        UserEntity actor = userRepository.findById(currentUserId)
                .orElseThrow(() -> new NotFoundException(
                        "USER_NOT_FOUND",
                        "Current user does not exist"
                ));

        UUID actorId = actor.getId();
        UUID courtId = item.getCourt().getId();

        boolean isOwner = item.getCourt().getOwnerUserId() != null
                && item.getCourt().getOwnerUserId().equals(actorId);

        boolean isAdmin = actor.getGlobalRoles().stream()
                .anyMatch(r -> r == GlobalRole.ADMIN);

        boolean isAssignedStaff = courtStaffAssignmentRepository
                .existsByCourt_IdAndUser_IdAndIsActiveTrue(courtId, actorId);

        if (!isOwner && !isAdmin && !isAssignedStaff) {
            throw new BadRequestException(
                    "FORBIDDEN_BOOKING_ACTION",
                    "You cannot update this booking item"
            );
        }

        OffsetDateTime now = OffsetDateTime.now();
        String action = normalizeAction(request.getAction());

        validateActionTime(item, action, now);

        BookingStatus oldStatus = item.getStatus();
        BookingStatus newStatus = mapAction(oldStatus, action);

        item.setStatus(newStatus);

        if (newStatus == BookingStatus.CONFIRMED) {
            item.setApprovedBy(actor);
            item.setApprovedAt(now);
        }

        if (newStatus == BookingStatus.REJECTED || newStatus == BookingStatus.CANCELLED) {
            item.setCancelledAt(now);
            item.setCancellationReason(request.getReason());
        }

        bookingItemRepository.save(item);

        domainEventBus.publish(new BookingItemStatusChangedEvent(
                item.getId(),
                item.getBookingOrder().getId(),
                item.getCourt().getId(),
                oldStatus,
                newStatus,
                actorId,
                now
        ));
    }

    private String normalizeAction(String actionRaw) {
        String action = actionRaw == null ? "" : actionRaw.trim().toUpperCase();

        return switch (action) {
            case "CHECK_IN" -> "START";
            case "START_PLAYING" -> "START_PLAY";
            case "CHECK_OUT" -> "CHECK_OUT";
            case "SETTLE", "COMPLETE_SETTLEMENT" -> "COMPLETE";
            default -> action;
        };
    }

    private void validateActionTime(BookingItemEntity item, String action, OffsetDateTime now) {
        OffsetDateTime start = item.getStartTime();
        OffsetDateTime end = item.getEndTime();

        switch (action) {
            case "APPROVE" -> {
                if (start != null && now.isAfter(start)) {
                    throw new BadRequestException(
                            "BOOKING_EXPIRED",
                            "Cannot approve a booking after its start time"
                    );
                }
            }
            case "REJECT" -> {
                if (start != null && now.isAfter(start)) {
                    throw new BadRequestException(
                            "BOOKING_EXPIRED",
                            "Cannot reject a booking after its start time"
                    );
                }
            }
            case "CANCEL" -> {
                if (start != null && now.isAfter(start)) {
                    throw new BadRequestException(
                            "BOOKING_EXPIRED",
                            "Cannot cancel a booking after its start time"
                    );
                }
            }
            case "START" -> {
                if (start == null) {
                    throw new BadRequestException(
                            "INVALID_BOOKING_TIME",
                            "Booking start time is missing"
                    );
                }

                OffsetDateTime earliest = start.minusMinutes(CHECK_IN_BEFORE_MINUTES);
                OffsetDateTime latest = start.plusMinutes(CHECK_IN_AFTER_MINUTES);

                if (now.isBefore(earliest) || now.isAfter(latest)) {
                    throw new BadRequestException(
                            "INVALID_CHECK_IN_TIME",
                            "Check-in is only allowed from 15 minutes before to 15 minutes after start time"
                    );
                }
            }
            case "CHECK_OUT" -> {
                if (end == null) {
                    throw new BadRequestException(
                            "INVALID_BOOKING_TIME",
                            "Booking end time is missing"
                    );
                }

                OffsetDateTime earliest = end.minusMinutes(CHECK_OUT_BEFORE_MINUTES);
                OffsetDateTime latest = end.plusMinutes(CHECK_OUT_AFTER_MINUTES);

                if (now.isBefore(earliest) || now.isAfter(latest)) {
                    throw new BadRequestException(
                            "INVALID_CHECK_OUT_TIME",
                            "Check-out is only allowed from 15 minutes before to 15 minutes after end time"
                    );
                }
            }
            case "COMPLETE" -> {
                if (item.getStatus() != BookingStatus.CHECKED_OUT) {
                    throw new BadRequestException(
                            "INVALID_BOOKING_ACTION",
                            "Settlement is only allowed after check-out"
                    );
                }
            }
            case "START_PLAY" -> {
                // Transition from CHECKED_IN to IN_PLAY - no additional time restriction
            }
            default -> throw new BadRequestException(
                    "INVALID_BOOKING_ACTION",
                    "Unsupported action"
            );
        }
    }

    private BookingStatus mapAction(BookingStatus current, String action) {
        return switch (current) {
            case PENDING -> switch (action) {
                case "APPROVE" -> BookingStatus.CONFIRMED;
                case "REJECT" -> BookingStatus.REJECTED;
                case "CANCEL" -> BookingStatus.CANCELLED;
                default -> throw new BadRequestException(
                        "INVALID_BOOKING_ACTION",
                        "Invalid action for PENDING"
                );
            };
            case CONFIRMED -> switch (action) {
                case "START" -> BookingStatus.CHECKED_IN;
                case "CANCEL" -> BookingStatus.CANCELLED;
                default -> throw new BadRequestException(
                        "INVALID_BOOKING_ACTION",
                        "Invalid action for CONFIRMED"
                );
            };
            case CHECKED_IN -> switch (action) {
                case "START_PLAY" -> BookingStatus.IN_PLAY;
                default -> throw new BadRequestException(
                        "INVALID_BOOKING_ACTION",
                        "Invalid action for CHECKED_IN"
                );
            };
            case IN_PLAY -> switch (action) {
                case "CHECK_OUT" -> BookingStatus.CHECKED_OUT;
                default -> throw new BadRequestException(
                        "INVALID_BOOKING_ACTION",
                        "Invalid action for IN_PLAY"
                );
            };
            case CHECKED_OUT -> switch (action) {
                case "COMPLETE" -> BookingStatus.COMPLETED;
                default -> throw new BadRequestException(
                        "INVALID_BOOKING_ACTION",
                        "Invalid action for CHECKED_OUT"
                );
            };
            default -> throw new BadRequestException(
                    "INVALID_BOOKING_STATUS",
                    "Booking item already closed"
            );
        };
    }
}
