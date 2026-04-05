package com.badmintonclub.modules.court.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("CourtOwnershipGuard Unit Tests")
class CourtOwnershipGuardTest {

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @InjectMocks
    private CourtOwnershipGuard courtOwnershipGuard;

    @Test
    @DisplayName("getOwnedCourt should throw NotFoundException when court does not exist")
    void getOwnedCourt_WhenCourtMissing_ThrowsNotFoundException() {
        UUID courtId = UUID.randomUUID();

        when(courtRepository.findById(courtId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courtOwnershipGuard.getOwnedCourt(courtId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Court not found with id");

        verifyNoInteractions(currentUserFacade);
    }

    @Test
    @DisplayName("getOwnedCourt should reject non-owner user")
    void getOwnedCourt_WhenOwnerMismatch_ThrowsAccessDeniedException() {
        UUID courtId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        Court court = new Court();
        court.setId(courtId);
        court.setOwnerUserId(ownerId);

        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);

        assertThatThrownBy(() -> courtOwnershipGuard.getOwnedCourt(courtId))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("do not have permission");
    }

    @Test
    @DisplayName("getOwnedCourt should reject courts without owner")
    void getOwnedCourt_WhenCourtOwnerIsNull_ThrowsAccessDeniedException() {
        UUID courtId = UUID.randomUUID();

        Court court = new Court();
        court.setId(courtId);
        court.setOwnerUserId(null);

        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(currentUserFacade.getCurrentUserId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> courtOwnershipGuard.getOwnedCourt(courtId))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("do not have permission");
    }

    @Test
    @DisplayName("getOwnedCourt should return court when current user is owner")
    void getOwnedCourt_WhenOwnerMatches_ReturnsCourt() {
        UUID courtId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();

        Court court = new Court();
        court.setId(courtId);
        court.setOwnerUserId(ownerId);

        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(currentUserFacade.getCurrentUserId()).thenReturn(ownerId);

        Court ownedCourt = courtOwnershipGuard.getOwnedCourt(courtId);

        assertThat(ownedCourt).isSameAs(court);
    }
}
