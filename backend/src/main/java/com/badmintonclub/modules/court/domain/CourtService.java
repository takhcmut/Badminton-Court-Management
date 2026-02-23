package com.badmintonclub.modules.court.domain;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.response.CourtOwnerViewResponse;
import com.badmintonclub.common.response.CourtUserViewResponse;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.modules.court.domain.model.OwnerCourtDetailDto;
import com.badmintonclub.modules.court.domain.model.PublicCourtDetailDto;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

@Service
public class CourtService {

	@Autowired
	private CourtRepository courtRepository;

	@Autowired
	private ObjectMapper objectMapper;

	@SuppressWarnings("null")
	public Court createCourt(Court court) {
		return courtRepository.save(court);
	}

	private static final TypeReference<Map<String, Object>> MAP_TYPE =
			new TypeReference<Map<String, Object>>() {};

	@SuppressWarnings("null")
	public Court updateCourt(Court court) {
		Court existingCourt = courtRepository.findById(court.getId())
				.orElseThrow(() -> new BadRequestException("404", "Court not found with id: " + court.getId()));
		System.out.println("court old: " + existingCourt);
		System.out.println("court updated: " + court);
		return courtRepository.save(court);
	}

	@SuppressWarnings("null")
	public void deleteCourt(UUID id) {
		courtRepository.deleteById(id);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> parseAmenities(Object raw, ObjectMapper om) {
		if (raw == null) return Collections.emptyMap();

		if (raw instanceof Map<?, ?> m) {
			return (Map<String, Object>) m;
		}
		try {
			Map<String, Object> converted = om.convertValue(raw, MAP_TYPE);
			if (converted != null && !converted.isEmpty()) return converted;
		} catch (IllegalArgumentException ignore) {
		}
		String json = String.valueOf(raw);
		if (json.isBlank() || "{}".equals(json.trim())) return Collections.emptyMap();

		try {
			return om.readValue(json, MAP_TYPE);
		} catch (Exception e) {
			return Collections.emptyMap();
		}
	}

	public PagedResponse<CourtOwnerViewResponse> getCourtsForOwner(
			UUID ownerId,
			String keyword,
			String status,
			Pageable pageable
	) {
		Page<OwnerCourtDetailDto> page = courtRepository.findOwnerCourtDetailsPaged(
				ownerId, keyword, status, pageable
		);

		Page<CourtOwnerViewResponse> mapped = page.map(dto -> CourtOwnerViewResponse.builder()
			.id(dto.getId())
			.name(dto.getName())
			.addressLine(dto.getAddressLine())
			.hourlyRate(dto.getHourlyRate())
			.openTime(dto.getOpenTime() != null ? dto.getOpenTime().toString() : null)
			.closeTime(dto.getCloseTime() != null ? dto.getCloseTime().toString() : null)

			.amenities(parseAmenities(dto.getAmenities(), objectMapper))
			.amenitiesCount(dto.getAmenitiesCount() != null ? dto.getAmenitiesCount() : 0)

			.rating(dto.getAvgRating() != null ? dto.getAvgRating() : 0.0)
			.totalReviews(dto.getReviewCount() != null ? dto.getReviewCount() : 0L)
			.build()
		);

		return PagedResponse.from(mapped);
	}

    public PagedResponse<CourtUserViewResponse> getCourtsForUser(
			String keyword,
			String city,
			String district,
			String status,
			Pageable pageable
	) {
		Page<PublicCourtDetailDto> page = courtRepository.findPublicCourtDetailsPaged(
				keyword, city, district, status,
				null, null,
				pageable
		);

		Page<CourtUserViewResponse> mapped = page.map(dto -> CourtUserViewResponse.builder()
			.id(dto.getId())
			.name(dto.getName())
			.addressLine(dto.getAddressLine())
			.hourlyRate(dto.getHourlyRate())

			.amenities(parseAmenities(dto.getAmenities(), objectMapper))
			.amenitiesCount(dto.getAmenitiesCount() != null ? dto.getAmenitiesCount() : 0)

			.rating(dto.getAvgRating() != null ? dto.getAvgRating() : 0.0)
			.totalReviews(dto.getReviewCount() != null ? dto.getReviewCount() : 0L)
			.build()
		);

		return PagedResponse.from(mapped);
	}

}