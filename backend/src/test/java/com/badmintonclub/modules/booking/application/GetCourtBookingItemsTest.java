package com.badmintonclub.modules.booking.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

@ExtendWith(MockitoExtension.class)
class GetCourtBookingItemsTest {

    @Mock
    private BookingItemRepository bookingItemRepository;

    @Mock
    private CourtRepository courtRepository;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ownerCanViewBookingsForOwnedCourt() {
        UUID courtId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Court court = court(courtId, ownerId);
        GetCourtBookingItems getCourtBookingItems =
                new GetCourtBookingItems(bookingItemRepository, courtRepository);

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(ownerId, "n/a", List.of(new SimpleGrantedAuthority("ROLE_OWNER")))
        );
        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(bookingItemRepository.findOwnerItemsByCourtId(courtId, null, null, null)).thenReturn(List.of());

        var result = getCourtBookingItems.execute(courtId, ownerId, null, null, null);

        assertThat(result.courtId()).isEqualTo(courtId);
        assertThat(result.courtName()).isEqualTo("Court A");
        assertThat(result.items()).isEmpty();
        verify(bookingItemRepository).findOwnerItemsByCourtId(courtId, null, null, null);
    }

    @Test
    void ownerCannotViewBookingsForAnotherOwnersCourt() {
        UUID courtId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        GetCourtBookingItems getCourtBookingItems =
                new GetCourtBookingItems(bookingItemRepository, courtRepository);

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(otherUserId, "n/a", List.of(new SimpleGrantedAuthority("ROLE_OWNER")))
        );
        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court(courtId, ownerId)));

        assertThatThrownBy(() -> getCourtBookingItems.execute(courtId, otherUserId, null, null, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminCanViewBookingsForAnyCourt() {
        UUID courtId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        GetCourtBookingItems getCourtBookingItems =
                new GetCourtBookingItems(bookingItemRepository, courtRepository);

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(adminId, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
        );
        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court(courtId, UUID.randomUUID())));
        when(bookingItemRepository.findOwnerItemsByCourtId(courtId, null, null, null)).thenReturn(List.of());

        var result = getCourtBookingItems.execute(courtId, adminId, null, null, null);

        assertThat(result.courtId()).isEqualTo(courtId);
        verify(bookingItemRepository).findOwnerItemsByCourtId(courtId, null, null, null);
    }

    private Court court(UUID courtId, UUID ownerId) {
        Court court = new Court();
        court.setId(courtId);
        court.setOwnerUserId(ownerId);
        court.setName("Court A");
        return court;
    }
}
