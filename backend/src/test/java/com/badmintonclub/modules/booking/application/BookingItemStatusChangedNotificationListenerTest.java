package com.badmintonclub.modules.booking.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.booking.domain.dto.BookingItemStatusChangedEvent;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingItemStatusChangedNotificationListener Unit Tests")
class BookingItemStatusChangedNotificationListenerTest {

    @Mock
    private BookingItemRepository bookingItemRepository;

    @Mock
    private NotificationSender notificationSender;

    @InjectMocks
    private BookingItemStatusChangedNotificationListener listener;

    @Test
    @DisplayName("onEvent should notify the booked user when a booking is confirmed")
    void onEvent_WhenConfirmed_SendsNotification() {
        UUID bookedUserId = UUID.randomUUID();
        UUID bookingItemId = UUID.randomUUID();
        UUID bookingOrderId = UUID.randomUUID();
        UUID courtId = UUID.randomUUID();

        UserEntity bookedUser = UserEntity.builder()
            .id(bookedUserId)
            .build();

        Court court = new Court();
        court.setId(courtId);
        court.setName("Court Alpha");

        BookingOrderEntity bookingOrder = BookingOrderEntity.builder()
            .id(bookingOrderId)
            .bookedByUser(bookedUser)
            .build();

        BookingItemEntity bookingItem = BookingItemEntity.builder()
            .id(bookingItemId)
            .court(court)
            .bookingOrder(bookingOrder)
            .startTime(OffsetDateTime.parse("2026-04-20T10:00:00+07:00"))
            .build();

        when(bookingItemRepository.findByIdWithNotificationContext(bookingItemId))
            .thenReturn(Optional.of(bookingItem));

        listener.onEvent(new BookingItemStatusChangedEvent(
            bookingItemId,
            bookingOrderId,
            courtId,
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            UUID.randomUUID(),
            OffsetDateTime.now()
        ));

        ArgumentCaptor<NotificationMessage> notificationCaptor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(notificationSender).send(notificationCaptor.capture());

        NotificationMessage notification = notificationCaptor.getValue();
        assertThat(notification.getRecipient()).isEqualTo(bookedUserId.toString());
        assertThat(notification.getType()).isEqualTo("booking");
        assertThat(notification.getActionUrl()).isEqualTo("/my-bookings");
    }
}
