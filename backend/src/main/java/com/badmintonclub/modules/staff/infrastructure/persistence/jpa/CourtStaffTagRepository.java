package com.badmintonclub.modules.staff.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffTagEntity;

public interface CourtStaffTagRepository extends JpaRepository<CourtStaffTagEntity, UUID> {

    List<CourtStaffTagEntity> findAllByCourt_IdAndIsActiveTrue(UUID courtId);

    Optional<CourtStaffTagEntity> findByIdAndCourt_Id(UUID id, UUID courtId);

    boolean existsByCourt_IdAndCodeIgnoreCase(UUID courtId, String code);
}