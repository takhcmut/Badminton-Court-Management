package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

@Repository
public interface CourtRepository extends JpaRepository<Court, UUID> {
	
}
