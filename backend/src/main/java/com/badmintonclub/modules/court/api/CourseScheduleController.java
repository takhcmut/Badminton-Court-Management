package com.badmintonclub.modules.court.api;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.modules.court.application.CourtScheduleService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/court-schedule")
public class CourseScheduleController {
	@Autowired
	private CourtScheduleService courseScheduleService;

	@DeleteMapping("/{id}")
	public ApiResponse<String> deleteCourtSchedule(@PathVariable UUID id) {
		courseScheduleService.deleteCourseScheduleById(id);
		return ApiResponse.<String>builder()
				.code(HttpStatus.ACCEPTED.toString())
				.status(HttpStatus.NO_CONTENT)
				.details("no content").build();
	}
}
