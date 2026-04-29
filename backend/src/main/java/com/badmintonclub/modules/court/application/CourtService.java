package com.badmintonclub.modules.court.application;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.InternalServerException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.CourtFilterOptionsResponse;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.domain.model.CourtCityDistrictWardProjection;
import com.badmintonclub.modules.court.domain.model.OwnerCourtDetailDto;
import com.badmintonclub.modules.court.domain.model.PublicCourtDetailDto;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court.CourtStatus;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtPhotoRepositoryCustom;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtScheduleRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper.CourtTimePolicy;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class CourtService {
	
    private final CourtRepository courtRepository;
    private final CourtScheduleRepository scheduleRepo;
    private final CourtPhotoRepositoryCustom photoRepo;
    private final CourtTimePolicy timePolicy;
    private final ObjectMapper objectMapper;
    private final CurrentUserFacade currentUserFacade;
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final TypeReference<Map<String,Object>> MAP_TYPE = new TypeReference<>() {};

    public CourtService(
        CourtRepository courtRepository,
        CourtScheduleRepository scheduleRepo,
        CourtPhotoRepositoryCustom photoRepo,
        CourtTimePolicy timePolicy,
        ObjectMapper objectMapper,
        CurrentUserFacade currentUserFacade
    ) {
        this.courtRepository = courtRepository;
        this.scheduleRepo = scheduleRepo;
        this.photoRepo = photoRepo;
        this.timePolicy = timePolicy;
        this.objectMapper = objectMapper;
        this.currentUserFacade = currentUserFacade;
    }

    @Transactional
    public Court insertCourt(Court court) {
        UUID id = courtRepository.insertCourt(court);

        LocalTime open = timePolicy.resolveOpen(court.getOpenTime());
        LocalTime close = timePolicy.resolveClose(court.getCloseTime());
        timePolicy.validate(open, close);
        scheduleRepo.upsertAllDays(id, open, close);

        photoRepo.replace(id, court.getPhotos());

        return courtRepository.findById(id)
            .orElseThrow(() -> new InternalServerException("500", "Created court not found: " + id));
    }

    @Transactional
    public Court updateCourt(Court court) {
        if (court.getId() == null) throw new BadRequestException("400", "Court id is required");

        int updated = courtRepository.updateCourt(court);
        if (updated == 0) throw new NotFoundException("404", "Court not found with id: " + court.getId());

        if (court.getOpenTime() != null || court.getCloseTime() != null) {
            LocalTime open = timePolicy.resolveOpen(court.getOpenTime());
            LocalTime close = timePolicy.resolveClose(court.getCloseTime());
            timePolicy.validate(open, close);
            scheduleRepo.upsertAllDays(court.getId(), open, close);
        }

        if (court.getPhotos() != null) {
            photoRepo.replace(court.getId(), court.getPhotos());
        }

        return courtRepository.findById(court.getId())
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + court.getId()));
    }

    @Transactional
    public void deleteCourt(UUID id) {
        Court court = courtRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + id));
        if (court.getDeletedAt() != null) return;
        court.setStatus(CourtStatus.INACTIVE);
        court.setDeletedAt(OffsetDateTime.now());
        court.setUpdatedAt(OffsetDateTime.now());

        courtRepository.save(court);
    }

    public PagedResponse<CourtResponse> getCourtsForUser(
        String keyword,
        String city,
        String ward,
        String status,
        BigDecimal minRate,
        BigDecimal maxRate,
        Pageable pageable
    ) {
        UUID viewerId = currentUserFacade.getCurrentUserIdOrNull();
        Page<PublicCourtDetailDto> page = courtRepository.findPublicCourtDetailsPaged(
            viewerId,
            hasRole("ROLE_ADMIN"),
            trimToNull(keyword),
            trimToNull(city),
            trimToNull(ward),
            trimToNull(status),
            minRate,
            maxRate,
            pageable
        );

        Page<CourtResponse> mapped = page.map(dto -> CourtResponse.builder()
            .id(dto.getId())
            .name(dto.getName())
            .coverPhotoUrl(dto.getCoverPhotoUrl())
            .addressLine(dto.getAddressLine())
            .city(dto.getCity())
            .district(dto.getDistrict())
            .ward(dto.getWard())

            .latitude(dto.getLatitude())
            .longitude(dto.getLongitude())

            .schedulesJson(dto.getSchedulesJson())
            .pricingRulesJson(dto.getPricingRulesJson())

            .hourlyRate(dto.getHourlyRate())
            .minPricePerHour(dto.getMinPricePerHour())
            .maxPricePerHour(dto.getMaxPricePerHour())
            .hasPricingRules(nvl(dto.getHasPricingRules(), false))

            .openTime(dto.getOpenTime() != null ? dto.getOpenTime().format(HM) : null)
            .closeTime(dto.getCloseTime() != null ? dto.getCloseTime().format(HM) : null)

            .status(toCourtStatus(dto.getStatus())) 
            .amenities(toAmenitiesMap(dto.getAmenities()))
            .amenitiesCount(nvl(dto.getAmenitiesCount(), 0))

            .rating(nvl(dto.getAvgRating(), 0.0))
            .totalReviews(nvl(dto.getReviewCount(), 0L))
            .build()
        );

        return PagedResponse.from(mapped);
    }

    public PagedResponse<CourtResponse> getCourtsForOwner(
        UUID ownerId,
        String keyword,
        String city,
        String ward,
        String district,
        String status,
        Pageable pageable
    ) {
        Page<OwnerCourtDetailDto> page = courtRepository.findOwnerCourtDetailsPaged(
            ownerId,
            trimToNull(keyword),
            trimToNull(city),
            trimToNull(ward),
            trimToNull(district),
            trimToNull(status),
            pageable
        );

        Page<CourtResponse> mapped = page.map(dto -> CourtResponse.builder()
            .id(dto.getId())
            .name(dto.getName())
            .coverPhotoUrl(dto.getCoverPhotoUrl())
            .addressLine(dto.getAddressLine())
            .city(dto.getCity())
            .district(dto.getDistrict())
            .ward(dto.getWard())

            .latitude(dto.getLatitude())
            .longitude(dto.getLongitude())

            .isPublic(nvl(dto.getIsPublic(), false))
            .schedulesJson(dto.getSchedulesJson())
            .pricingRulesJson(dto.getPricingRulesJson())

            .hourlyRate(dto.getHourlyRate())
            .minPricePerHour(dto.getMinPricePerHour())
            .maxPricePerHour(dto.getMaxPricePerHour())
            .hasPricingRules(nvl(dto.getHasPricingRules(), false))

            .openTime(dto.getOpenTime() != null ? dto.getOpenTime().format(HM) : null)
            .closeTime(dto.getCloseTime() != null ? dto.getCloseTime().format(HM) : null)

            .status(toCourtStatus(dto.getStatus())) 
            .amenities(toAmenitiesMap(dto.getAmenities()))
            .amenitiesCount(nvl(dto.getAmenitiesCount(), 0))

            .rating(nvl(dto.getAvgRating(), 0.0))
            .totalReviews(nvl(dto.getReviewCount(), 0L))
            .activeBookingCount(nvl(dto.getActiveBookingCount(), 0L))
            .totalRevenue(nvl(dto.getTotalRevenue(), BigDecimal.ZERO))
            .reportCount(nvl(dto.getReportCount(), 0L))
            .build()
        );

        return PagedResponse.from(mapped);
    }
    
    public CourtFilterOptionsResponse getCourtFilterOptions() {
        List<CourtCityDistrictWardProjection> rows = courtRepository.findAllLocationOptions();
        List<String> statuses = courtRepository.findAllAvailableStatuses();

        Set<String> citySet = new LinkedHashSet<>();
        Map<String, Set<String>> districtsByCitySet = new LinkedHashMap<>();
        Map<String, Set<String>> wardsByCitySet = new LinkedHashMap<>();

        for (CourtCityDistrictWardProjection row : rows) {
            String city = trimToNull(row.getCity());
            String district = trimToNull(row.getDistrict());
            String ward = trimToNull(row.getWard());

            if (city == null) continue;

            citySet.add(city);

            districtsByCitySet.computeIfAbsent(city, k -> new LinkedHashSet<>());
            wardsByCitySet.computeIfAbsent(city, k -> new LinkedHashSet<>());

            if (district != null) {
                districtsByCitySet.get(city).add(district);
            }

            if (ward != null) {
                wardsByCitySet.get(city).add(ward);
            }
        }

        Map<String, List<String>> districtsByCity = new LinkedHashMap<>();
        for (var entry : districtsByCitySet.entrySet()) {
            districtsByCity.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }

        Map<String, List<String>> wardsByCity = new LinkedHashMap<>();
        for (var entry : wardsByCitySet.entrySet()) {
            wardsByCity.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }

        return CourtFilterOptionsResponse.builder()
            .cities(new ArrayList<>(citySet))
            .districtsByCity(districtsByCity)
            .wardsByCity(wardsByCity)
            .statuses(statuses == null ? List.of() : statuses)
            .build();
    }

    // ===== Helper =====
    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static <T> T nvl(T v, T dft) {
        return v != null ? v : dft;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toAmenitiesMap(Object v) {
        if (v == null) return Map.of();

        if (v instanceof Map<?, ?> m) return (Map<String, Object>) m;

        if (v instanceof String s) {
            return parseJsonToMap(s);
        }

        return Map.of();
    }

    private Map<String, Object> parseJsonToMap(String json) {
        if (json == null) return Map.of();
        String t = json.trim();
        if (t.isEmpty() || t.equals("null")) return Map.of();

        try {

            if (t.startsWith("[")) {
                return Map.of("_list", objectMapper.readValue(t, Object.class));
            }
            return objectMapper.readValue(t, MAP_TYPE);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private static CourtStatus toCourtStatus(String s) {

        if (s == null || s.trim().isEmpty()) return CourtStatus.ACTIVE;
        String raw = s.trim();
        String normalized = raw.toUpperCase();

        try {
            return CourtStatus.valueOf(normalized); // ACTIVE / INACTIVE / ...
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(
                "400", 
                "Invalid court status value: '" + raw + "'. Allowed: " + java.util.Arrays.toString(CourtStatus.values())
            );
        }
    }

    private boolean hasRole(String role) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }
}
