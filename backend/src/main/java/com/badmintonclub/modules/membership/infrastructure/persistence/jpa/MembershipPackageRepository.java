package com.badmintonclub.modules.membership.infrastructure.persistence.jpa;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipPackageEntity;

public interface MembershipPackageRepository extends JpaRepository<MembershipPackageEntity, UUID> {

    List<MembershipPackageEntity> findByActiveTrueOrderByCreatedAtDesc();

    List<MembershipPackageEntity> findByOwner_IdOrderByCreatedAtDesc(UUID ownerId);
}
