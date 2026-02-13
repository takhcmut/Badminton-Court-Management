package com.badmintonclub.modules.court.api;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.CourtRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.modules.court.domain.CourtService;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.mapper.CourtMapper;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/courts")
public class CourtController {
	@Autowired
	private CourtService courtService;

	@PostMapping
	public ApiResponse<CourtResponse> createCourt(@Valid @RequestBody CourtRequest courtRequest) {
		Court court = courtService.createCourt(CourtMapper.toEntity(courtRequest));
		CourtResponse courtResponse = CourtMapper.toResponse(court);
		return ApiResponse.<CourtResponse>builder()
				.code(HttpStatus.CREATED.toString())
				.status(HttpStatus.CREATED)
				.details(courtResponse).build();
	}

	@PutMapping("/{id}")
	public ApiResponse<CourtResponse> updateCourt(@Valid @RequestBody CourtRequest courtRequest, @PathVariable UUID id) {
		Court updatedCourt = CourtMapper.toEntity(courtRequest);
		updatedCourt.setId(id);
		updatedCourt = courtService.updateCourt(updatedCourt);
		CourtResponse courtResponse = CourtMapper.toResponse(updatedCourt);
		return ApiResponse.<CourtResponse>builder()
				.code(HttpStatus.CREATED.toString())
				.status(HttpStatus.CREATED)
				.details(courtResponse).build();
	}

	@DeleteMapping("/{id}")
    public ApiResponse<String> deleteCourt(@PathVariable UUID id) {
        courtService.deleteCourt(id);
        return ApiResponse.<String>builder()
				.code(HttpStatus.ACCEPTED.toString())
				.status(HttpStatus.NO_CONTENT)
				.details("no content").build();
    }
}
