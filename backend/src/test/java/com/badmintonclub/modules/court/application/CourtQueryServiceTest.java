package com.badmintonclub.modules.court.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.CourtAvailabilityResponse;
import com.badmintonclub.common.response.CourtDetailResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.booking.application.BookingBlockingService;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtPhoto;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtPricingRule;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtReview;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtSchedule;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtPricingRuleRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtReviewRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtScheduleRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("CourtQueryService Unit Tests")
class CourtQueryServiceTest {

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private CourtScheduleRepository courtScheduleRepository;

    @Mock
    private CourtPricingRuleRepository courtPricingRuleRepository;

    @Mock
    private CourtReviewRepository courtReviewRepository;

    @Mock
    private BookingOrderRepository bookingOrderRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @Mock
    private BookingBlockingService bookingBlockingService;

    @InjectMocks
    private CourtQueryService courtQueryService;

    private UUID courtId;
    private Court court;

    @BeforeEach
    void setUp() {
        courtId = UUID.randomUUID();

        court = new Court();
        court.setId(courtId);
        court.setOwnerUserId(UUID.randomUUID());
        court.setName("Court A");
        court.setAddressLine("12 Main St");
        court.setWard("Ward 1");
        court.setDistrict("District 1");
        court.setCity("HCM");
        court.setHourlyRate(new BigDecimal("100000.00"));
        court.setIsPublic(true);
        court.setStatus(Court.CourtStatus.ACTIVE);
    }

    @Test
    @DisplayName("getCourtDetail should return default open-close time when schedule is empty")
    void getCourtDetail_WithNoSchedule_UsesDefaultTimes() {
        CourtPhoto p1 = new CourtPhoto();
        p1.setUrl("https://cdn.example.com/2.jpg");
        p1.setSortOrder(2);

        CourtPhoto p2 = new CourtPhoto();
        p2.setUrl("https://cdn.example.com/1.jpg");
        p2.setSortOrder(1);

        court.setCourtPhotos(List.of(p1, p2));

        CourtReview review1 = new CourtReview();
        review1.setRating((short) 4);
        CourtReview review2 = new CourtReview();
        review2.setRating((short) 5);

        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(courtScheduleRepository.findByCourtIdOrderByDayOfWeekAsc(courtId)).thenReturn(List.of());
        when(courtReviewRepository.findByCourtId(courtId)).thenReturn(List.of(review1, review2));

        CourtDetailResponse result = courtQueryService.getCourtDetail(courtId);

        assertThat(result.getId()).isEqualTo(courtId);
        assertThat(result.getOpenTime()).isEqualTo("06:00");
        assertThat(result.getCloseTime()).isEqualTo("22:00");
        assertThat(result.getAverageRating()).isEqualTo(4.5);
        assertThat(result.getReviewCount()).isEqualTo(2L);
        assertThat(result.getPhotos()).containsExactly(
            "https://cdn.example.com/1.jpg",
            "https://cdn.example.com/2.jpg"
        );
        assertThat(result.getImageUrl()).isEqualTo("https://cdn.example.com/1.jpg");
    }

    @Test
    @DisplayName("getCourtDetail should throw NotFoundException when court does not exist")
    void getCourtDetail_WhenCourtMissing_ThrowsNotFound() {
        when(courtRepository.findById(courtId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courtQueryService.getCourtDetail(courtId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("Court not found with id");
    }

    @Test
    @DisplayName("getAvailability should map slot status and pricing correctly")
    void getAvailability_WithBookingsAndRules_ReturnsExpectedSlots() {
        CourtSchedule schedule = new CourtSchedule();
        schedule.setCourtId(courtId);
        schedule.setDayOfWeek((short) 1);
        schedule.setOpenTime(LocalTime.of(6, 0));
        schedule.setCloseTime(LocalTime.of(9, 0));

        CourtPricingRule rule = new CourtPricingRule();
        rule.setCourtId(courtId);
        rule.setDayOfWeek((short) 1);
        rule.setStartTime(LocalTime.of(7, 0));
        rule.setEndTime(LocalTime.of(8, 0));
        rule.setPricePerHour(new BigDecimal("150000.00"));

        BookingItemEntity inPlay = BookingItemEntity.builder()
            .startTime(OffsetDateTime.parse("2026-03-16T07:00:00+07:00"))
            .endTime(OffsetDateTime.parse("2026-03-16T08:00:00+07:00"))
            .status(BookingStatus.IN_PLAY)
            .build();

        BookingItemEntity confirmed = BookingItemEntity.builder()
            .startTime(OffsetDateTime.parse("2026-03-16T08:00:00+07:00"))
            .endTime(OffsetDateTime.parse("2026-03-16T09:00:00+07:00"))
            .status(BookingStatus.CONFIRMED)
            .build();

        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(courtScheduleRepository.findByCourtIdAndDayOfWeek(courtId, (short) 1))
            .thenReturn(Optional.of(schedule));
        when(courtPricingRuleRepository.findByCourtIdAndDayOfWeekOrderByStartTimeAsc(courtId, (short) 1))
            .thenReturn(List.of(rule));
        when(bookingOrderRepository.getBookingByTimeAndStatusAndCourtId(eq(courtId), any(), any(), any()))
            .thenReturn(new ArrayList<>(List.of(confirmed, inPlay)));
        when(bookingBlockingService.filterBlocking(any()))
            .thenReturn(new ArrayList<>(List.of(confirmed, inPlay)));
        when(currentUserFacade.getCurrentUserIdOrNull()).thenReturn(null);

        CourtAvailabilityResponse result = courtQueryService.getAvailability(courtId, "2026-03-16");

        assertThat(result.getCourtId()).isEqualTo(courtId);
        assertThat(result.getDate()).isEqualTo("2026-03-16");
        assertThat(result.getSlots()).hasSize(3);

        assertThat(result.getSlots().get(0).getTime()).isEqualTo("06:00");
        assertThat(result.getSlots().get(0).getStatus()).isEqualTo("AVAILABLE");
        assertThat(result.getSlots().get(0).getPrice()).isEqualByComparingTo("100000.00");

        assertThat(result.getSlots().get(1).getTime()).isEqualTo("07:00");
        assertThat(result.getSlots().get(1).getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(result.getSlots().get(1).getPrice()).isEqualByComparingTo("150000.00");

        assertThat(result.getSlots().get(2).getTime()).isEqualTo("08:00");
        assertThat(result.getSlots().get(2).getStatus()).isEqualTo("BOOKED");
        assertThat(result.getSlots().get(2).getPrice()).isEqualByComparingTo("100000.00");
    }
}
