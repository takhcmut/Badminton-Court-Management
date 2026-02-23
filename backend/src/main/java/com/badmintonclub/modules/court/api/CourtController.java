package com.badmintonclub.modules.court.api;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.CourtOwnerSearchRequest;
import com.badmintonclub.common.request.CourtRequest;
import com.badmintonclub.common.request.CourtUserSearchRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.CourtOwnerViewResponse;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.common.response.CourtUserViewResponse;
import com.badmintonclub.common.response.PagedResponse;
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
	public ResponseEntity<ApiResponse<CourtResponse>> createCourt(
			@Valid @RequestBody CourtRequest courtRequest) {

		Court court = courtService.createCourt(CourtMapper.toEntity(courtRequest));
		CourtResponse courtResponse = CourtMapper.toResponse(court);

		ApiResponse<CourtResponse> response = ApiResponse.<CourtResponse>builder()
				.code(HttpStatus.CREATED.toString())
				.status(HttpStatus.CREATED)
				.details(courtResponse)
				.build();

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PutMapping("/{id}")
	public ApiResponse<CourtResponse> updateCourt(@Valid @RequestBody CourtRequest courtRequest,
			@PathVariable UUID id) {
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

    @GetMapping
    public ApiResponse<PagedResponse<CourtUserViewResponse>> getCourtsForUser(
            @Valid @ModelAttribute CourtUserSearchRequest req
    ) {
        Pageable pageable = PageRequest.of(req.getPage(), req.getSize());

        return ApiResponse.<PagedResponse<CourtUserViewResponse>>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(courtService.getCourtsForUser(
                        req.getKeyword(),
                        req.getCity(),
                        req.getDistrict(),
                        req.getStatus(),
                        pageable
                ))
                .build();
    }

    @GetMapping("/owner/{ownerId}")
    public ApiResponse<PagedResponse<CourtOwnerViewResponse>> getCourtsForOwner(
            @PathVariable UUID ownerId,
            @Valid @ModelAttribute CourtOwnerSearchRequest req
    ) {
        Pageable pageable;
            pageable = PageRequest.of(req.getPage(), req.getSize());

        return ApiResponse.<PagedResponse<CourtOwnerViewResponse>>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(courtService.getCourtsForOwner(
                        ownerId,
                        req.getKeyword(),
                        req.getStatus(),
                        pageable
                ))
                .build();
    }
}
