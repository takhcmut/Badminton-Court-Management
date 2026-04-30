package com.badmintonclub.modules.booking.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.request.booking.CreateBookingItemRequest;
import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.booking.BookingOrderResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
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

@ExtendWith(MockitoExtension.class)
class CreateBookingTest {

    @Mock
    private BookingOrderRepository bookingOrderRepository;

    @Mock
    private BookingParticipantRepository bookingParticipantRepository;

    @Mock
    private BookingItemRepresentativeRepository bookingItemRepresentativeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private BookingMapper bookingMapper;

    @Mock
    private DomainEventBus domainEventBus;

    @Mock
    private BookingBlockingService bookingBlockingService;

    @Mock
    private MembershipService membershipService;

    @InjectMocks
    private CreateBooking createBooking;

    @Test
    @DisplayName("eligible member discount is applied to booking item and order totals")
    void execute_AppliesMembershipDiscountToBookingPrice() {
        UUID userId = UUID.randomUUID();
        UUID courtId = UUID.randomUUID();
        Court court = new Court();
        court.setId(courtId);
        court.setName("Court A");
        CreateBookingRequest request = request(courtId, userId, BigDecimal.valueOf(100_000));

        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(bookingOrderRepository.getBookingByTimeAndStatusAndCourtId(
                any(),
                any(),
                any(),
                anySet()
        )).thenReturn(List.of());
        when(bookingBlockingService.filterBlocking(List.of())).thenReturn(List.of());
        when(membershipService.getCourtBookingDiscountPercent(userId)).thenReturn(5);
        when(bookingOrderRepository.save(any(BookingOrderEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(bookingMapper.toOrderResponse(any(BookingOrderEntity.class)))
                .thenReturn(BookingOrderResponse.builder().id(UUID.randomUUID()).build());

        createBooking.execute(request);

        ArgumentCaptor<BookingOrderEntity> orderCaptor = ArgumentCaptor.forClass(BookingOrderEntity.class);
        verify(bookingOrderRepository).save(orderCaptor.capture());
        BookingOrderEntity savedOrder = orderCaptor.getValue();
        assertThat(savedOrder.getTotalPrice()).isEqualByComparingTo("95000");
        assertThat(savedOrder.getItems()).hasSize(1);
        assertThat(savedOrder.getItems().get(0).getPrice()).isEqualByComparingTo("95000");
        verify(bookingParticipantRepository).save(any(BookingParticipantEntity.class));
        verify(bookingItemRepresentativeRepository).save(any(BookingItemRepresentativeEntity.class));
    }

    private CreateBookingRequest request(UUID courtId, UUID userId, BigDecimal price) {
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        CreateBookingItemRequest item = new CreateBookingItemRequest();
        item.setStartTime(start);
        item.setEndTime(start.plusHours(1));
        item.setPrice(price);

        CreateBookingRequest request = new CreateBookingRequest();
        request.setCourtId(courtId);
        request.setBookedByUserId(userId);
        request.setIsGuest(false);
        request.setItems(List.of(item));
        return request;
    }
}
