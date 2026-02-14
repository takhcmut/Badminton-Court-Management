package com.badmintonclub.modules.court.domain;

import java.util.UUID;
import java.util.List;

import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.response.CourtOwnerViewResponse;
import com.badmintonclub.common.response.CourtUserViewResponse;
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

	public List<CourtOwnerViewResponse> getAllCourtsForOwner(UUID ownerId) {
		List<Object[]> results = courtRepository.findOwnerCourtDetails(ownerId);

		return results.stream().map(row -> {

			Court court = (Court) row[0];
			Double rating = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
			Long totalReviews = row[2] != null ? ((Number) row[2]).longValue() : 0L;
			String openTime = row[3] != null ? row[3].toString() : null;
			String closeTime = row[4] != null ? row[4].toString() : null;
			return CourtOwnerViewResponse.builder()
					.id(court.getId())
					.name(court.getName())
					.addressLine(court.getAddressLine())
					.hourlyRate(court.getHourlyRate())
					.openTime(openTime)
					.closeTime(closeTime)
					.amenitiesCount(
							court.getAmenities() != null
									? court.getAmenities().size()
									: 0)
					.rating(rating)
					.totalReviews(totalReviews)
					.build();

		}).collect(Collectors.toList());
	}

	public List<CourtUserViewResponse> getAllCourtsForUser() {
		List<Object[]> results = courtRepository.findUserCourtDetails();
		return results.stream().map(row -> {
			Court court = (Court) row[0];
			Double rating = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
			Long totalReviews = row[2] != null ? ((Number) row[2]).longValue() : 0L;
			return CourtUserViewResponse.builder()
					.id(court.getId())
					.name(court.getName())
					.addressLine(court.getAddressLine())
					.hourlyRate(court.getHourlyRate())
					.amenities(court.getAmenities())
					.rating(rating)
					.totalReviews(totalReviews)
					.build();
		}).collect(Collectors.toList());
	}

}