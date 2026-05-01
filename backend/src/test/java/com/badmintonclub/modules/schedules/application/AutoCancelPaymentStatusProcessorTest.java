package com.badmintonclub.modules.schedules.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.booking.application.BookingBlockingService;
import com.badmintonclub.modules.booking.domain.model.BookingOrderStatus;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

@ExtendWith(MockitoExtension.class)
class AutoCancelPaymentStatusProcessorTest {

    @Mock
    private BookingItemRepository bookingItemRepository;

    @Mock
    private BookingOrderRepository bookingOrderRepository;

    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;

    @Mock
    private PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    @Mock
    private BookingBlockingService bookingBlockingService;

    @InjectMocks
    private AutoCancelLateCheckInProcessor lateCheckInProcessor;

    @InjectMocks
    private AutoCancelUnpaidDepositProcessor unpaidDepositProcessor;

    @InjectMocks
    private AutoCancelExpiredPendingBookingProcessor expiredPendingBookingProcessor;

    @Test
    @DisplayName("late check-in cancellation does not turn an already paid booking into unpaid")
    void lateCheckInCancellation_DoesNotOverwritePaidStatusWithUnpaid() {
        UUID itemId = UUID.randomUUID();
        BookingOrderEntity order = BookingOrderEntity.builder()
                .id(UUID.randomUUID())
                .status(BookingOrderStatus.CONFIRMED)
                .build();
        BookingItemEntity item = BookingItemEntity.builder()
                .id(itemId)
                .bookingOrder(order)
                .status(BookingStatus.CONFIRMED)
                .paymentStatus(PaymentStatus.PAID)
                .startTime(OffsetDateTime.now().minusMinutes(30))
                .build();

        when(bookingItemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(paymentTransactionRepository.findByBookingItemIdAndTransactionTypeAndStatus(
                eq(itemId),
                any(PaymentTransactionType.class),
                eq(PaymentTransactionStatus.PAID)
        )).thenReturn(List.of());
        when(bookingItemRepository.countActiveItemsByOrderId(
                eq(order.getId()),
                any()
        )).thenReturn(0L);

        lateCheckInProcessor.processItem(itemId);

        assertThat(item.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(item.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        verify(bookingItemRepository).save(item);
    }

    @Test
    @DisplayName("unpaid booking deposit deadline expiry still cancels unpaid booking")
    void unpaidDepositDeadlineExpiry_CancelsUnpaidBooking() {
        UUID itemId = UUID.randomUUID();
        BookingOrderEntity order = BookingOrderEntity.builder()
                .id(UUID.randomUUID())
                .status(BookingOrderStatus.CONFIRMED)
                .build();
        BookingItemEntity item = BookingItemEntity.builder()
                .id(itemId)
                .bookingOrder(order)
                .status(BookingStatus.CONFIRMED)
                .paymentStatus(PaymentStatus.UNPAID)
                .approvedAt(OffsetDateTime.now().minusHours(13))
                .startTime(OffsetDateTime.now().plusHours(1))
                .build();

        when(bookingItemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(paymentCheckinEligibilityService.hasPaidDeposit(itemId)).thenReturn(false);
        when(bookingItemRepository.countActiveItemsByOrderId(eq(order.getId()), any())).thenReturn(0L);

        unpaidDepositProcessor.processItem(itemId);

        assertThat(item.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(item.getPaymentStatus()).isEqualTo(PaymentStatus.CANCELLED);
        verify(bookingItemRepository).save(item);
    }

    @Test
    @DisplayName("paid booking is not processed by unpaid deposit expiration")
    void unpaidDepositProcessor_SkipsPaidBooking() {
        UUID itemId = UUID.randomUUID();
        BookingOrderEntity order = BookingOrderEntity.builder()
                .id(UUID.randomUUID())
                .status(BookingOrderStatus.CONFIRMED)
                .build();
        BookingItemEntity item = BookingItemEntity.builder()
                .id(itemId)
                .bookingOrder(order)
                .status(BookingStatus.CONFIRMED)
                .paymentStatus(PaymentStatus.PAID)
                .approvedAt(OffsetDateTime.now().minusHours(13))
                .startTime(OffsetDateTime.now().plusHours(1))
                .build();

        when(bookingItemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(paymentCheckinEligibilityService.hasPaidDeposit(itemId)).thenReturn(true);

        unpaidDepositProcessor.processItem(itemId);

        assertThat(item.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(item.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        verify(bookingItemRepository, never()).save(item);
    }
}
