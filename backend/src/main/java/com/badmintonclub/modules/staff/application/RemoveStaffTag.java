package com.badmintonclub.modules.staff.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.staff.domain.dto.StaffTagRemovedEvent;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffTagEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentTagRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffTagRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RemoveStaffTag {

    private final CourtStaffAssignmentRepository assignmentRepository;
    private final CourtStaffTagRepository tagRepository;
    private final CourtStaffAssignmentTagRepository assignmentTagRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public void execute(UUID assignmentId, UUID tagId, UUID removedByUserId) {
        CourtStaffAssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new NotFoundException("STAFF_ASSIGNMENT_NOT_FOUND", "Staff assignment does not exist"));

        CourtStaffTagEntity tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new NotFoundException("STAFF_TAG_NOT_FOUND", "Staff tag does not exist"));

        assignmentTagRepository.deleteByAssignmentAndTag(assignment, tag);

        domainEventBus.publish(new StaffTagRemovedEvent(
                assignment.getId(),
                tag.getId(),
                assignment.getCourt().getId(),
                assignment.getUser().getId(),
                removedByUserId,
                OffsetDateTime.now()
        ));
    }
}