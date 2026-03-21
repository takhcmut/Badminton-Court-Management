package com.badmintonclub.modules.booking.application;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteApprovedEvent;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingInviteApprovedParticipantListener implements DomainEventListener<BookingInviteApprovedEvent> {

    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof BookingInviteApprovedEvent;
    }

    @Override
    @Transactional
    public void onEvent(BookingInviteApprovedEvent event) {
        BookingInviteEntity invite = bookingInviteRepository.findById(event.inviteId())
                .orElseThrow();

        boolean exists = bookingParticipantRepository.existsByBookingOrderIdAndUserId(
                invite.getBookingOrder().getId(),
                invite.getInvitedUser().getId()
        );

        if (exists) {
            return;
        }

        BookingParticipantEntity participant = BookingParticipantEntity.builder()
                .bookingOrder(invite.getBookingOrder())
                .user(invite.getInvitedUser())
                .joinedByInviteId(invite.getId())
                .isHost(false)
                .build();

        bookingParticipantRepository.save(participant);
    }
}