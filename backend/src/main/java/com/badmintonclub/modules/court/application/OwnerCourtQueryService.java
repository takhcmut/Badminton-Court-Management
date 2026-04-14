package com.badmintonclub.modules.court.application;

import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.response.CourtAvailabilityResponse;
import com.badmintonclub.common.response.CourtDetailResponse;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

@Service
@Transactional(readOnly = true)
public class OwnerCourtQueryService {

    private final CourtService courtService;
    private final CourtQueryService courtQueryService;
    private final CourtOwnershipGuard courtOwnershipGuard;
    private final CurrentUserFacade currentUserFacade;

    public OwnerCourtQueryService(
        CourtService courtService,
        CourtQueryService courtQueryService,
        CourtOwnershipGuard courtOwnershipGuard,
        CurrentUserFacade currentUserFacade
    ) {
        this.courtService = courtService;
        this.courtQueryService = courtQueryService;
        this.courtOwnershipGuard = courtOwnershipGuard;
        this.currentUserFacade = currentUserFacade;
    }

    public PagedResponse<CourtResponse> getMyCourts(
        String keyword,
        String city,
        String ward,
        String district,
        String status,
        Pageable pageable
    ) {
        return courtService.getCourtsForOwner(
            currentUserFacade.getCurrentUserId(),
            keyword,
            city,
            ward,
            district,
            status,
            pageable
        );
    }

    public CourtDetailResponse getMyCourtDetail(UUID courtId) {
        Court court = courtOwnershipGuard.getOwnedCourt(courtId);
        return courtQueryService.buildCourtDetail(court);
    }

    public CourtAvailabilityResponse getMyCourtAvailability(UUID courtId, String dateText) {
        Court court = courtOwnershipGuard.getOwnedCourt(courtId);
        return courtQueryService.buildAvailability(court, dateText);
    }
}
