package com.badmintonclub.modules.staff.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.staff.AssignCourtStaffRequest;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.staff.domain.dto.StaffAssignedToCourtEvent;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AssignCourtStaff {

    private final CourtRepository courtRepository;
    private final UserRepository userRepository;
    private final CourtStaffAssignmentRepository assignmentRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public CourtStaffAssignmentEntity execute(UUID courtId, UUID assignedByUserId, AssignCourtStaffRequest req) {
        Court court = courtRepository.findById(courtId)
                .orElseThrow(() -> new NotFoundException("COURT_NOT_FOUND", "Court does not exist"));

        UserEntity user = userRepository.findById(req.getUserId())
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User does not exist"));

        UserEntity assignedBy = null;
        if (assignedByUserId != null) {
            assignedBy = userRepository.findById(assignedByUserId)
                    .orElseThrow(() -> new NotFoundException("ASSIGNED_BY_NOT_FOUND", "Assigned by user does not exist"));
        }

        // Check active assignment anywhere
        var activeAssignmentOpt = assignmentRepository.findByUser_IdAndIsActiveTrue(req.getUserId());

        if (activeAssignmentOpt.isPresent()) {
            CourtStaffAssignmentEntity activeAssignment = activeAssignmentOpt.get();

            if (activeAssignment.getCourt().getId().equals(courtId)) {
                throw new ConflictException(
                        "STAFF_ALREADY_ASSIGNED",
                        "User is already active staff in this court"
                );
            }

            throw new ConflictException(
                    "STAFF_ALREADY_ASSIGNED_OTHER_COURT",
                    "User is already assigned to another active court"
            );
        }

        var existedOpt = assignmentRepository.findByCourt_IdAndUser_Id(courtId, req.getUserId());

        CourtStaffAssignmentEntity saved;
        if (existedOpt.isPresent()) {
            CourtStaffAssignmentEntity existed = existedOpt.get();

            existed.setIsActive(true);
            existed.setAssignedAt(OffsetDateTime.now());
            existed.setAssignedBy(assignedBy);
            existed.setDeactivatedAt(null);
            existed.setDeactivatedBy(null);
            existed.setNote(req.getNote());

            saved = assignmentRepository.save(existed);
        } else {
            CourtStaffAssignmentEntity entity = CourtStaffAssignmentEntity.builder()
                    .court(court)
                    .user(user)
                    .assignedBy(assignedBy)
                    .assignedAt(OffsetDateTime.now())
                    .isActive(true)
                    .note(req.getNote())
                    .build();

            saved = assignmentRepository.save(entity);
        }

        domainEventBus.publish(new StaffAssignedToCourtEvent(
                saved.getId(),
                court.getId(),
                user.getId(),
                assignedBy != null ? assignedBy.getId() : null,
                OffsetDateTime.now()
        ));

        return saved;
    }
}