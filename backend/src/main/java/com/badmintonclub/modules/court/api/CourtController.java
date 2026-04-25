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
import com.badmintonclub.common.response.OwnerCourtDashboardSummaryResponse;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.court.application.CourtPricingService;
import com.badmintonclub.modules.court.application.CourtQueryService;
import com.badmintonclub.modules.court.application.CourtService;
import com.badmintonclub.modules.court.application.GetMyManagedCourt;
import com.badmintonclub.modules.court.application.OwnerCourtDashboardService;
import com.badmintonclub.modules.court.application.OwnerCourtQueryService;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.mapper.CourtMapper;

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
    private OwnerCourtQueryService ownerCourtQueryService;

    @Autowired
    private GetMyManagedCourt getMyManagedCourt;

    @Autowired(required = false)
    private OwnerCourtDashboardService ownerCourtDashboardService;

    @Autowired
    private CurrentUserFacade currentUserFacade;

    @PostMapping
    public ResponseEntity<ApiResponse<CourtResponse>> createCourt(
            @Valid @RequestBody CourtRequest courtRequest
    ) {
        Court entity = CourtMapper.toEntity(courtRequest);
        Court created = courtService.insertCourt(entity);
        CourtResponse response = CourtMapper.toResponse(created);

        ApiResponse<CourtResponse> body = ApiResponse.<CourtResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(response)
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CourtResponse>> updateCourt(
            @PathVariable UUID id,
            @Valid @RequestBody CourtRequest courtRequest
    ) {
        Court entity = CourtMapper.toEntity(courtRequest);
        entity.setId(id);

        Court updated = courtService.updateCourt(entity);
        CourtResponse response = CourtMapper.toResponse(updated);

        ApiResponse<CourtResponse> body = ApiResponse.<CourtResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(response)
                .build();

        return ResponseEntity.ok(body);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> deleteCourt(@PathVariable UUID id) {
        courtService.deleteCourt(id);

        return ApiResponse.<String>builder()
                .code(HttpStatus.NO_CONTENT.toString())
                .status(HttpStatus.NO_CONTENT)
                .details("Court deleted successfully")
                .build();
    }

    /**
     * Public / player APIs
     */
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
            @Valid @ModelAttribute CourtAvailabilityRequest request
    ) {
        return ApiResponse.<CourtAvailabilityResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(courtQueryService.getAvailability(courtId, request.getDate()))
                .build();
    }

    @GetMapping
    public ApiResponse<PagedResponse<CourtResponse>> getCourtsForUser(
            @Valid @ModelAttribute CourtUserSearchRequest request
    ) {
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());

        return ApiResponse.<PagedResponse<CourtResponse>>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(courtService.getCourtsForUser(
                        request.getKeyword(),
                        request.getCity(),
                        request.getWard(),
                        request.getStatus(),
                        request.getMinRate(),
                        request.getMaxRate(),
                        pageable
                ))
                .build();
    }

    @GetMapping("/owner/{ownerId}")
    public ApiResponse<PagedResponse<CourtResponse>> getCourtsForOwner(
            @PathVariable UUID ownerId,
            @Valid @ModelAttribute CourtOwnerSearchRequest request
    ) {
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());

        return ApiResponse.<PagedResponse<CourtResponse>>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(courtService.getCourtsForOwner(
                        ownerId,
                        request.getKeyword(),
                        request.getCity(),
                        request.getWard(),
                        request.getDistrict(),
                        request.getStatus(),
                        pageable
                ))
                .build();
    }

    /**
     * Owner-only APIs
     */
    @GetMapping("/my")
    public ApiResponse<PagedResponse<CourtResponse>> getMyCourts(
            @Valid @ModelAttribute CourtOwnerSearchRequest request
    ) {
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());

        return ApiResponse.<PagedResponse<CourtResponse>>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(ownerCourtQueryService.getMyCourts(
                        request.getKeyword(),
                        request.getCity(),
                        request.getWard(),
                        request.getDistrict(),
                        request.getStatus(),
                        pageable
                ))
                .build();
    }

    @GetMapping("/my/dashboard-summary")
    public ApiResponse<OwnerCourtDashboardSummaryResponse> getMyDashboardSummary() {
        if (ownerCourtDashboardService == null) {
            return ApiResponse.<OwnerCourtDashboardSummaryResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(OwnerCourtDashboardSummaryResponse.builder().build())
                .build();
        }

        return ApiResponse.<OwnerCourtDashboardSummaryResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(ownerCourtDashboardService.getMySummary())
            .build();
    }

    @GetMapping("/my/{courtId}")
    public ApiResponse<CourtDetailResponse> getMyCourtDetail(@PathVariable UUID courtId) {
        return ApiResponse.<CourtDetailResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(ownerCourtQueryService.getMyCourtDetail(courtId))
                .build();
    }

    @GetMapping("/my/{courtId}/availability")
    public ApiResponse<CourtAvailabilityResponse> getMyCourtAvailability(
            @PathVariable UUID courtId,
            @Valid @ModelAttribute CourtAvailabilityRequest request
    ) {
        return ApiResponse.<CourtAvailabilityResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(ownerCourtQueryService.getMyCourtAvailability(courtId, request.getDate()))
                .build();
    }

    /**
     * Pricing APIs
     */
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
    public ResponseEntity<ApiResponse<MyManagedCourtResponse>> getMyManagedCourt() {
        MyManagedCourtResponse details =
                getMyManagedCourt.execute(currentUserFacade.getCurrentUserId());

        return ResponseEntity.ok(
                ApiResponse.<MyManagedCourtResponse>builder()
                        .code("MY_MANAGED_COURT_FETCHED")
                        .status(HttpStatus.OK)
                        .details(details)
                        .build()
        );
    }
}
