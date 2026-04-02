package com.badmintonclub.modules.staff.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.staff.domain.dto.StaffTagAssignedEvent;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentTagEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffTagEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentTagRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffTagRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AssignStaffTag {

    private final CourtStaffAssignmentRepository assignmentRepository;
    private final CourtStaffTagRepository tagRepository;
    private final CourtStaffAssignmentTagRepository assignmentTagRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public void execute(UUID assignmentId, UUID tagId, UUID assignedByUserId) {
        CourtStaffAssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new NotFoundException("STAFF_ASSIGNMENT_NOT_FOUND", "Staff assignment does not exist"));

        CourtStaffTagEntity tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new NotFoundException("STAFF_TAG_NOT_FOUND", "Staff tag does not exist"));

        if (!assignment.getCourt().getId().equals(tag.getCourt().getId())) {
            throw new ConflictException("STAFF_TAG_COURT_MISMATCH", "Tag and assignment must belong to same court");
        }

        if (!Boolean.TRUE.equals(assignment.getIsActive())) {
            throw new ConflictException(
                "STAFF_ASSIGNMENT_INACTIVE",
                "Cannot assign tag to inactive staff assignment"
            );
        }

        if (assignmentTagRepository.existsByAssignmentAndTag(assignment, tag)) {
            throw new ConflictException("STAFF_TAG_ALREADY_ASSIGNED", "Tag already assigned to this staff");
        }

        UserEntity assignedBy = null;
        if (assignedByUserId != null) {
            assignedBy = userRepository.findById(assignedByUserId)
                    .orElseThrow(() -> new NotFoundException("ASSIGNED_BY_NOT_FOUND", "Assigned by user does not exist"));
        }

        CourtStaffAssignmentTagEntity entity = CourtStaffAssignmentTagEntity.builder()
                .assignment(assignment)
                .tag(tag)
                .assignedAt(OffsetDateTime.now())
                .assignedBy(assignedBy)
                .build();

        assignmentTagRepository.save(entity);

        domainEventBus.publish(new StaffTagAssignedEvent(
                assignment.getId(),
                tag.getId(),
                assignment.getCourt().getId(),
                assignment.getUser().getId(),
                assignedBy != null ? assignedBy.getId() : null,
                OffsetDateTime.now()
        ));
    }
}