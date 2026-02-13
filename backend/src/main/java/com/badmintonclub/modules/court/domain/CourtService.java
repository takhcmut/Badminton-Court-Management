package com.badmintonclub.modules.court.domain;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

@Service
public class CourtService {
	@Autowired
	private CourtRepository courtRepository;

	@SuppressWarnings("null")
	public Court createCourt(Court court) {
		return courtRepository.save(court);
	}
	
	@SuppressWarnings("null")
	public Court updateCourt(Court court) {
		Court existingCourt = courtRepository.findById(court.getId()).orElseThrow(() -> new BadRequestException("404", "Court not found with id: " + court.getId()));
		System.out.println("court old: "+ existingCourt);
		System.out.println("court updated: "+ court);
		return courtRepository.save(court);
	}

	@SuppressWarnings("null")
	public void deleteCourt(UUID id) {
		courtRepository.deleteById(id);
	}
}