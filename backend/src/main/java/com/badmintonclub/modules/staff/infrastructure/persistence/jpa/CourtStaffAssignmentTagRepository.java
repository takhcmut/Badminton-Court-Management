package com.badmintonclub.modules.staff.infrastructure.persistence.jpa;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentTagEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentTagId;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffTagEntity;

public interface CourtStaffAssignmentTagRepository
        extends JpaRepository<CourtStaffAssignmentTagEntity, CourtStaffAssignmentTagId> {

    boolean existsByAssignmentAndTag(CourtStaffAssignmentEntity assignment, CourtStaffTagEntity tag);

    void deleteByAssignmentAndTag(CourtStaffAssignmentEntity assignment, CourtStaffTagEntity tag);

    List<CourtStaffAssignmentTagEntity> findAllByAssignmentId(UUID assignmentId);
}