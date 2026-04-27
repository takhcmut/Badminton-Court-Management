package com.badmintonclub.modules.court.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.CourtAvailabilityResponse;
import com.badmintonclub.common.response.CourtDetailResponse;
import com.badmintonclub.common.response.CourtSlotResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.application.BookingBlockingService;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtPhoto;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtPricingRule;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtReview;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtSchedule;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtPricingRuleRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtReviewRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtScheduleRepository;

@Service
@Transactional(readOnly = true)
public class CourtQueryService {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final CourtRepository courtRepository;
    private final CourtScheduleRepository courtScheduleRepository;
    private final CourtPricingRuleRepository courtPricingRuleRepository;
    private final CourtReviewRepository courtReviewRepository;
    private final BookingOrderRepository bookingOrderRepository;
    private final CurrentUserFacade currentUserFacade;
    private final BookingBlockingService bookingBlockingService;

    public CourtQueryService(
        CourtRepository courtRepository,
        CourtScheduleRepository courtScheduleRepository,
        CourtPricingRuleRepository courtPricingRuleRepository,
        CourtReviewRepository courtReviewRepository,
        BookingOrderRepository bookingOrderRepository,
        CurrentUserFacade currentUserFacade,
        BookingBlockingService bookingBlockingService
    ) {
        this.courtRepository = courtRepository;
        this.courtScheduleRepository = courtScheduleRepository;
        this.courtPricingRuleRepository = courtPricingRuleRepository;
        this.courtReviewRepository = courtReviewRepository;
        this.bookingOrderRepository = bookingOrderRepository;
        this.currentUserFacade = currentUserFacade;
        this.bookingBlockingService = bookingBlockingService;
    }

    public CourtDetailResponse getCourtDetail(UUID courtId) {
        Court court = courtRepository.findById(courtId)
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + courtId));

        return buildCourtDetail(court);
    }

    public CourtAvailabilityResponse getAvailability(UUID courtId, String dateText) {
        Court court = courtRepository.findById(courtId)
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + courtId));

        return buildAvailability(court, dateText);
    }

    public CourtDetailResponse buildCourtDetail(Court court) {
        UUID courtId = court.getId();
        List<CourtSchedule> schedules = courtScheduleRepository.findByCourtIdOrderByDayOfWeekAsc(courtId);
        List<CourtReview> reviews = courtReviewRepository.findByCourtId(courtId);

        String openTime = "06:00";
        String closeTime = "22:00";

        if (!schedules.isEmpty()) {
            CourtSchedule first = schedules.get(0);
            if (first.getOpenTime() != null) {
                openTime = first.getOpenTime().format(HM);
            }
            if (first.getCloseTime() != null) {
                closeTime = first.getCloseTime().format(HM);
            }
        }

        long reviewCount = reviews.size();
        double averageRating = reviews.stream()
            .map(CourtReview::getRating)
            .filter(Objects::nonNull)
            .mapToInt(Short::intValue)
            .average()
            .orElse(0.0);

        List<String> photos = extractPhotoUrls(court);

        return CourtDetailResponse.builder()
            .id(court.getId())
            .ownerUserId(court.getOwnerUserId())
            .name(court.getName())
            .addressLine(court.getAddressLine())
            .ward(court.getWard())
            .wardCode(court.getWardCode())
            .district(court.getDistrict())
            .districtCode(court.getDistrictCode())
            .city(court.getCity())
            .provinceCode(court.getProvinceCode())
            .fullAddress(buildFullAddress(court))
            .latitude(court.getLatitude())
            .longitude(court.getLongitude())
            .hourlyRate(court.getHourlyRate())
            .basePrice(court.getHourlyRate())
            .amenities(court.getAmenities() != null ? court.getAmenities() : Collections.emptyMap())
            .photos(photos)
            .imageUrl(resolvePrimaryPhoto(photos))
            .status(court.getStatus() != null ? court.getStatus().name() : null)
            .isPublic(court.getIsPublic())
            .openTime(openTime)
            .closeTime(closeTime)
            .averageRating(averageRating)
            .reviewCount(reviewCount)
            .build();
    }

    public CourtAvailabilityResponse buildAvailability(Court court, String dateText) {
        UUID courtId = court.getId();
        LocalDate date = LocalDate.parse(dateText);
        short dayOfWeek = toDayOfWeek(date);

        CourtSchedule schedule = courtScheduleRepository
            .findByCourtIdAndDayOfWeek(courtId, dayOfWeek)
            .orElse(null);

        LocalTime openTime = schedule != null && schedule.getOpenTime() != null
            ? schedule.getOpenTime()
            : LocalTime.of(6, 0);

        LocalTime closeTime = schedule != null && schedule.getCloseTime() != null
            ? schedule.getCloseTime()
            : LocalTime.of(22, 0);

        List<CourtPricingRule> rules = courtPricingRuleRepository
            .findByCourtIdAndDayOfWeekOrderByStartTimeAsc(courtId, dayOfWeek);

        BigDecimal basePrice = court.getHourlyRate() == null
            ? BigDecimal.ZERO
            : court.getHourlyRate();

        OffsetDateTime dayStart = date.atStartOfDay(VN_ZONE).toOffsetDateTime();
        OffsetDateTime dayEnd = date.plusDays(1).atStartOfDay(VN_ZONE).toOffsetDateTime();

        List<BookingItemEntity> bookings = bookingOrderRepository.getBookingByTimeAndStatusAndCourtId(
            courtId,
            dayStart,
            dayEnd,
            List.of(
                BookingStatus.PENDING,
                BookingStatus.CONFIRMED,
                BookingStatus.CHECKED_IN,
                BookingStatus.IN_PLAY
            )
        );

        List<BookingItemEntity> blockingBookings = bookingBlockingService == null
            ? bookings
            : bookingBlockingService.filterBlocking(bookings);

        blockingBookings.sort(Comparator.comparing(BookingItemEntity::getStartTime)
            .thenComparing(BookingItemEntity::getEndTime));

        UUID currentUserId = currentUserFacade.getCurrentUserIdOrNull();

        List<CourtSlotResponse> slots = new ArrayList<>();
        LocalTime cursor = openTime;
        int index = 0;

        while (cursor.isBefore(closeTime)) {
            LocalTime end = cursor.plusHours(1);
            if (end.isAfter(closeTime)) {
                break;
            }

            OffsetDateTime slotStart = date.atTime(cursor).atZone(VN_ZONE).toOffsetDateTime();
            OffsetDateTime slotEnd = date.atTime(end).atZone(VN_ZONE).toOffsetDateTime();

            while (index < blockingBookings.size()
                && !blockingBookings.get(index).getEndTime().isAfter(slotStart)) {
                index++;
            }

            BigDecimal price = resolvePrice(cursor, basePrice, rules);
            String status = "AVAILABLE";
            boolean bookedByCurrentUser = false;

            if (index < blockingBookings.size()) {
                BookingItemEntity booking = blockingBookings.get(index);

                boolean overlap =
                    slotStart.isBefore(booking.getEndTime()) &&
                    slotEnd.isAfter(booking.getStartTime());

                if (overlap) {
                    status = booking.getStatus() == BookingStatus.IN_PLAY ? "IN_PROGRESS" : "BOOKED";

                    if (booking.getStatus() != BookingStatus.PENDING) {
                        UUID bookedByUserId = extractBookedByUserId(booking);
                        bookedByCurrentUser = currentUserId != null
                            && bookedByUserId != null
                            && bookedByUserId.equals(currentUserId);
                    }
                }
            }

            slots.add(CourtSlotResponse.builder()
                .id(cursor.format(HM))
                .time(cursor.format(HM))
                .endTime(end.format(HM))
                .price(price)
                .status(status)
                .bookedByCurrentUser(bookedByCurrentUser)
                .build());

            cursor = end;
        }

        return CourtAvailabilityResponse.builder()
            .courtId(courtId)
            .date(dateText)
            .slots(slots)
            .build();
    }

    private UUID extractBookedByUserId(BookingItemEntity booking) {
        if (booking.getBookingOrder() == null || booking.getBookingOrder().getBookedByUser() == null) {
            return null;
        }
        return booking.getBookingOrder().getBookedByUser().getId();
    }

    private List<String> extractPhotoUrls(Court court) {
        if (court.getCourtPhotos() == null || court.getCourtPhotos().isEmpty()) {
            return Collections.emptyList();
        }

        return court.getCourtPhotos().stream()
            .filter(Objects::nonNull)
            .sorted(Comparator.comparing(
                CourtPhoto::getSortOrder,
                Comparator.nullsLast(Integer::compareTo)
            ))
            .map(CourtPhoto::getUrl)
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(url -> !url.isEmpty())
            .collect(Collectors.toList());
    }

    private String buildFullAddress(Court court) {
        return Arrays.asList(
                court.getAddressLine(),
                court.getWard(),
                court.getDistrict(),
                court.getCity()
            ).stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(", "));
    }

    private String resolvePrimaryPhoto(List<String> photos) {
        if (photos == null || photos.isEmpty()) {
            return "";
        }
        return photos.get(0);
    }

    private short toDayOfWeek(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case SUNDAY -> 0;
            case MONDAY -> 1;
            case TUESDAY -> 2;
            case WEDNESDAY -> 3;
            case THURSDAY -> 4;
            case FRIDAY -> 5;
            case SATURDAY -> 6;
        };
    }

    private BigDecimal resolvePrice(LocalTime time, BigDecimal basePrice, List<CourtPricingRule> rules) {
        for (CourtPricingRule rule : rules) {
            if (!time.isBefore(rule.getStartTime()) && time.isBefore(rule.getEndTime())) {
                return rule.getPricePerHour();
            }
        }
        return basePrice;
    }
}
