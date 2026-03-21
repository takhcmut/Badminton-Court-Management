package com.badmintonclub.modules.court.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.MyManagedCourtResponse;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.projection.MyManagedCourtProjection;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetMyManagedCourt {

    private final CourtRepository courtRepository;
    private final CourtStaffAssignmentRepository courtStaffAssignmentRepository;

    public MyManagedCourtResponse execute(UUID actorId) {
        return courtRepository.findManagedCourtByOwnerId(actorId)
                .map(row -> toResponse(row, "OWNER"))
                .or(() -> courtStaffAssignmentRepository.findActiveCourtByStaffUserId(actorId)
                        .map(row -> toResponse(row, "STAFF")))
                .orElseThrow(() -> new NotFoundException(
                        "COURT_FOR_ACTOR_NOT_FOUND",
                        "No managed court found for actor: " + actorId
                ));
    }

    private MyManagedCourtResponse toResponse(
            MyManagedCourtProjection row,
            String role
    ) {
        return MyManagedCourtResponse.builder()
                .courtId(row.getCourtId())
                .courtName(row.getCourtName())
                .addressLine(row.getAddressLine())
                .ward(row.getWard())
                .district(row.getDistrict())
                .city(row.getCity())
                .role(role)
                .build();
    }
}