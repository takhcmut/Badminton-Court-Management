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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.CourtAvailabilityRequest;
import com.badmintonclub.common.request.CourtOwnerSearchRequest;
import com.badmintonclub.common.request.CourtPricingSaveRequest;
import com.badmintonclub.common.request.CourtRequest;
import com.badmintonclub.common.request.CourtUserSearchRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.CourtAvailabilityResponse;
import com.badmintonclub.common.response.CourtDetailResponse;
import com.badmintonclub.common.response.CourtFilterOptionsResponse;
import com.badmintonclub.common.response.CourtPricingDetailResponse;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.common.response.MyManagedCourtResponse;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.modules.court.application.CourtPricingService;
import com.badmintonclub.modules.court.application.CourtQueryService;
import com.badmintonclub.modules.court.application.CourtService;
import com.badmintonclub.modules.court.application.GetMyManagedCourt;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.mapper.CourtMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/courts")
public class CourtController {
	@Autowired
	private CourtService courtService;
        @Autowired
        private CourtPricingService courtPricingService;
        @Autowired
        private CourtQueryService courtQueryService;
        @Autowired
        private GetMyManagedCourt getMyManagedCourt;

	@PostMapping
        public ResponseEntity<ApiResponse<CourtResponse>> createCourt(
                @Valid @RequestBody CourtRequest courtRequest
        ) {
                Court entity = CourtMapper.toEntity(courtRequest); 
                Court created = courtService.insertCourt(entity);  

                CourtResponse res = CourtMapper.toResponse(created);

                var body = ApiResponse.<CourtResponse>builder()
                        .code(HttpStatus.CREATED.toString())
                        .status(HttpStatus.CREATED)
                        .details(res)
                        .build();

                return ResponseEntity.status(HttpStatus.CREATED).body(body);
        }

	@PutMapping("/{id}")
        public ResponseEntity<ApiResponse<CourtResponse>> updateCourt(
                @PathVariable UUID id,
                @Valid @RequestBody CourtRequest courtRequest
        ) {
                Court toUpdate = CourtMapper.toEntity(courtRequest);
                toUpdate.setId(id);

                Court updated = courtService.updateCourt(toUpdate);
                CourtResponse res = CourtMapper.toResponse(updated);

                var body = ApiResponse.<CourtResponse>builder()
                        .code(HttpStatus.OK.toString())
                        .status(HttpStatus.OK)
                        .details(res)
                        .build();

                return ResponseEntity.ok(body);
        }

	@DeleteMapping("/{id}")
	public ApiResponse<String> deleteCourt(@PathVariable UUID id) {
		courtService.deleteCourt(id);
		return ApiResponse.<String>builder()
				.code(HttpStatus.ACCEPTED.toString())
				.status(HttpStatus.NO_CONTENT)
				.details("no content").build();
	}

        @GetMapping("/{courtId}")
        public ApiResponse<CourtDetailResponse> getCourtDetail(@PathVariable UUID courtId) {
                return ApiResponse.<CourtDetailResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(courtQueryService.getCourtDetail(courtId))
                .build();
        }

        @GetMapping("/{courtId}/availability")
        public ApiResponse<CourtAvailabilityResponse> getCourtAvailability(
                @PathVariable UUID courtId,
                @Valid @ModelAttribute CourtAvailabilityRequest req
        ) {
                return ApiResponse.<CourtAvailabilityResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(courtQueryService.getAvailability(courtId, req.getDate()))
                .build();
        }

        @GetMapping
        public ApiResponse<PagedResponse<CourtResponse>> getCourtsForUser(
                        @Valid @ModelAttribute CourtUserSearchRequest req,
                        HttpServletRequest request
                ) {

                Pageable pageable = PageRequest.of(req.getPage(), req.getSize());

                return ApiResponse.<PagedResponse<CourtResponse>>builder()
                        .code(HttpStatus.OK.toString())
                        .status(HttpStatus.OK)
                        .details(courtService.getCourtsForUser(
                                req.getKeyword(),
                                req.getCity(),
                                req.getWard(),
                                req.getStatus(),
                                req.getMinRate(),
                                req.getMaxRate(),
                                pageable
                        ))
                        .build();
        }

        @GetMapping("/owner/{ownerId}")
        public ApiResponse<PagedResponse<CourtResponse>> getCourtsForOwner(
                        @PathVariable UUID ownerId,
                        @Valid @ModelAttribute CourtOwnerSearchRequest req
        ) {
                Pageable pageable = PageRequest.of(req.getPage(), req.getSize());

                return ApiResponse.<PagedResponse<CourtResponse>>builder()
                        .code(HttpStatus.OK.toString())
                        .status(HttpStatus.OK)
                        .details(courtService.getCourtsForOwner(
                                ownerId,
                                req.getKeyword(),
                                req.getCity(),
                                req.getWard(),
                                req.getStatus(),
                                pageable
                        ))
                        .build();
        }
        @GetMapping("/{courtId}/pricing")
        public ApiResponse<CourtPricingDetailResponse> getCourtPricingDetail(@PathVariable UUID courtId) {
                return ApiResponse.<CourtPricingDetailResponse>builder()
                        .code(HttpStatus.OK.toString())
                        .status(HttpStatus.OK)
                        .details(courtPricingService.getDetail(courtId))
                        .build();
        }

        @PutMapping("/{courtId}/pricing")
        public ApiResponse<String> saveCourtPricing(
        @PathVariable UUID courtId,
        @Valid @RequestBody CourtPricingSaveRequest request
        ) {
                courtPricingService.save(courtId, request);

                return ApiResponse.<String>builder()
                        .code(HttpStatus.OK.toString())
                        .status(HttpStatus.OK)
                        .details("Court pricing updated successfully")
                        .build();
        }
        
        @GetMapping("/filter-options")
        public ApiResponse<CourtFilterOptionsResponse> getFilterOptions() {
                CourtFilterOptionsResponse details = courtService.getCourtFilterOptions();

                return ApiResponse.<CourtFilterOptionsResponse>builder()
                        .code(HttpStatus.OK.toString())
                        .status(HttpStatus.OK)
                        .details(details)
                        .build();
        }

        @GetMapping("/my-managed-court")
        public ResponseEntity<ApiResponse<MyManagedCourtResponse>> getMyManagedCourt(
                @RequestParam UUID actorId
        ) {
                MyManagedCourtResponse details = getMyManagedCourt.execute(actorId);

                return ResponseEntity.ok(
                        ApiResponse.<MyManagedCourtResponse>builder()
                                .code("MY_MANAGED_COURT_FETCHED")
                                .status(HttpStatus.OK)
                                .details(details)
                                .build()
                );
        }
}
