package com.badmintonclub.modules.court.application;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

@Component
public class CourtOwnershipGuard {

    private final CourtRepository courtRepository;
    private final CurrentUserFacade currentUserFacade;

    public CourtOwnershipGuard(
        CourtRepository courtRepository,
        CurrentUserFacade currentUserFacade
    ) {
        this.courtRepository = courtRepository;
        this.currentUserFacade = currentUserFacade;
    }

    public Court getOwnedCourt(UUID courtId) {
        Court court = courtRepository.findById(courtId)
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + courtId));

        UUID currentUserId = currentUserFacade.getCurrentUserId();

        if (court.getOwnerUserId() == null || !court.getOwnerUserId().equals(currentUserId)) {
            throw new AccessDeniedException("You do not have permission to access this court");
        }

        return court;
    }
}