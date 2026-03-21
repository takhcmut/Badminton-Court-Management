package com.badmintonclub.modules.staff.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.modules.staff.domain.dto.CourtStaffAssignmentDto;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetCourtStaffAssignments {

    private final CourtStaffAssignmentRepository courtStaffAssignmentRepository;

    @Transactional(readOnly = true)
    public List<CourtStaffAssignmentDto> execute(UUID courtId) {
        return courtStaffAssignmentRepository.findAllByCourt_IdAndIsActiveTrue(courtId).stream()
                .map(item -> CourtStaffAssignmentDto.builder()
                        .assignmentId(item.getId())
                        .userId(item.getUser().getId())
                        .fullName(item.getUser().getFullName())
                        .email(item.getUser().getEmail())
                        .isActive(item.getIsActive())
                        .note(item.getNote())
                        .assignedAt(item.getCreatedAt())
                        .build())
                .toList();
    }
}