package com.badmintonclub.modules.court.application;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtScheduleRepository;

@Service
public class CourtScheduleService {
	@Autowired
	CourtScheduleRepository courseScheduleRepository;

	public void deleteCourseScheduleById(UUID courtId) {
		courseScheduleRepository.deleteById(courtId);
	}
}
