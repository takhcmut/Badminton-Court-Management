package com.badmintonclub.modules.staff.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.staff.domain.dto.StaffUnassignedFromCourtEvent;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeactivateCourtStaff {

    private final CourtStaffAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public void execute(UUID assignmentId, UUID deactivatedByUserId, String note) {
        CourtStaffAssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new NotFoundException(
                        "STAFF_ASSIGNMENT_NOT_FOUND",
                        "Staff assignment does not exist"
                ));

        if (!Boolean.TRUE.equals(assignment.getIsActive())) {
            throw new ConflictException(
                    "STAFF_ASSIGNMENT_ALREADY_INACTIVE",
                    "Staff assignment is already inactive"
            );
        }

        UserEntity deactivatedBy = null;
        if (deactivatedByUserId != null) {
            deactivatedBy = userRepository.findById(deactivatedByUserId)
                    .orElseThrow(() -> new NotFoundException(
                            "DEACTIVATED_BY_NOT_FOUND",
                            "Deactivated by user does not exist"
                    ));
        }

        assignment.setIsActive(false);
        assignment.setDeactivatedAt(OffsetDateTime.now());
        assignment.setDeactivatedBy(deactivatedBy);
        assignment.setNote(note);

        assignmentRepository.save(assignment);

        domainEventBus.publish(new StaffUnassignedFromCourtEvent(
                assignment.getId(),
                assignment.getCourt().getId(),
                assignment.getUser().getId(),
                deactivatedBy != null ? deactivatedBy.getId() : null,
                OffsetDateTime.now()
        ));
    }
}