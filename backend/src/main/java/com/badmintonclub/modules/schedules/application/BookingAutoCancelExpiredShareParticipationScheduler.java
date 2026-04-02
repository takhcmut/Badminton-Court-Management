package com.badmintonclub.modules.schedules.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingAutoCancelExpiredShareParticipationScheduler {

    private final BookingInviteRepository bookingInviteRepository;
    private final AutoCancelExpiredShareParticipationService autoCancelExpiredShareParticipationService;

    @Scheduled(fixedDelay = 60000)
    public void autoCancelExpiredShareParticipations() {
        List<UUID> inviteIds = bookingInviteRepository.findExpiredConfirmedInvites(
                BookingInviteStatus.ACCEPTED,
                OffsetDateTime.now(),
                List.of(PaymentStatus.UNPAID, PaymentStatus.PENDING, PaymentStatus.FAILED)
        ).stream().map(BookingInviteEntity -> BookingInviteEntity.getId()).toList();

        inviteIds.forEach(autoCancelExpiredShareParticipationService::cancelParticipationAsync);
    }
}
