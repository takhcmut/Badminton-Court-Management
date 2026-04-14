package com.badmintonclub.modules.court.api;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.badmintonclub.common.request.CourtPricingSaveRequest;
import com.badmintonclub.common.request.CourtRequest;
import com.badmintonclub.common.response.CourtAvailabilityResponse;
import com.badmintonclub.common.response.CourtDetailResponse;
import com.badmintonclub.common.response.CourtFilterOptionsResponse;
import com.badmintonclub.common.response.CourtPricingDetailResponse;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.common.response.CourtSlotResponse;
<<<<<<< HEAD
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
=======
import com.badmintonclub.common.response.PagedResponse;
>>>>>>> f8dd6bb (feat/club&fix)
import com.badmintonclub.modules.court.application.CourtPricingService;
import com.badmintonclub.modules.court.application.CourtQueryService;
import com.badmintonclub.modules.court.application.CourtService;
import com.badmintonclub.modules.court.application.GetMyManagedCourt;
import com.badmintonclub.modules.court.application.OwnerCourtQueryService;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court.CourtStatus;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = CourtController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {
    CourtController.class,
    JacksonAutoConfiguration.class,
    HttpMessageConvertersAutoConfiguration.class,
    WebMvcAutoConfiguration.class,
    ValidationAutoConfiguration.class
})
class CourtControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CourtService courtService;

    @MockBean
    private CourtQueryService courtQueryService;

    @MockBean
    private CourtPricingService courtPricingService;

    @MockBean
    private OwnerCourtQueryService ownerCourtQueryService;

    @MockBean
    private GetMyManagedCourt getMyManagedCourt;

    @MockBean
    private CurrentUserFacade currentUserFacade;

    private UUID testCourtId;
    private UUID testOwnerId;
    private Court testCourt;
    private CourtRequest testCourtRequest;

    @BeforeEach
    void setUp() {
        testCourtId = UUID.randomUUID();
        testOwnerId = UUID.randomUUID();

        // Setup test court entity
        testCourt = new Court();
        testCourt.setId(testCourtId);
        testCourt.setOwnerUserId(testOwnerId);
        testCourt.setName("Test Badminton Court");
        testCourt.setAddressLine("123 Test Street");
        testCourt.setWard("Ward 1");
        testCourt.setDistrict("District 1");
        testCourt.setCity("Ho Chi Minh City");
        testCourt.setLatitude(new BigDecimal("10.7769"));
        testCourt.setLongitude(new BigDecimal("106.7009"));
        testCourt.setHourlyRate(new BigDecimal("100000.00"));
        testCourt.setAmenities(Map.of("parking", true, "wifi", true));
        testCourt.setIsPublic(true);
        testCourt.setStatus(CourtStatus.ACTIVE);
        testCourt.setCreatedAt(OffsetDateTime.now());
        testCourt.setUpdatedAt(OffsetDateTime.now());

        // Setup test court request
        testCourtRequest = new CourtRequest();
        testCourtRequest.setOwnerUserId(testOwnerId);
        testCourtRequest.setName("Test Badminton Court");
        testCourtRequest.setAddressLine("123 Test Street");
        testCourtRequest.setWard("Ward 1");
        testCourtRequest.setDistrict("District 1");
        testCourtRequest.setCity("Ho Chi Minh City");
        testCourtRequest.setLatitude(new BigDecimal("10.7769"));
        testCourtRequest.setLongitude(new BigDecimal("106.7009"));
        testCourtRequest.setHourlyRate(new BigDecimal("100000.00"));
        testCourtRequest.setOpenTime(LocalTime.of(6, 0));
        testCourtRequest.setCloseTime(LocalTime.of(22, 0));
        testCourtRequest.setAmenities(Map.of("parking", true, "wifi", true));
        testCourtRequest.setIsPublic(true);
        testCourtRequest.setStatus(CourtStatus.ACTIVE);
    }

    @Nested
    @DisplayName("POST /api/courts - Create Court")
    class CreateCourtTests {

        @Test
        @DisplayName("Should create court successfully with valid request")
        void createCourt_WithValidRequest_ReturnsCreated() throws Exception {
            when(courtService.insertCourt(any(Court.class))).thenReturn(testCourt);

            mockMvc.perform(post("/api/courts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.details.id").value(testCourtId.toString()))
                    .andExpect(jsonPath("$.details.name").value("Test Badminton Court"))
                    .andExpect(jsonPath("$.details.addressLine").value("123 Test Street"));

            verify(courtService, times(1)).insertCourt(any(Court.class));
        }

        @Test
        @DisplayName("Should return bad request when court name is missing")
        void createCourt_WithMissingName_ReturnsBadRequest() throws Exception {
            testCourtRequest.setName(null);

            mockMvc.perform(post("/api/courts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isBadRequest());

            verify(courtService, never()).insertCourt(any(Court.class));
        }

        @Test
        @DisplayName("Should return bad request when address line is missing")
        void createCourt_WithMissingAddressLine_ReturnsBadRequest() throws Exception {
            testCourtRequest.setAddressLine(null);

            mockMvc.perform(post("/api/courts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isBadRequest());

            verify(courtService, never()).insertCourt(any(Court.class));
        }

        @Test
        @DisplayName("Should return bad request when owner user id is missing")
        void createCourt_WithMissingOwnerId_ReturnsBadRequest() throws Exception {
            testCourtRequest.setOwnerUserId(null);

            mockMvc.perform(post("/api/courts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isBadRequest());

            verify(courtService, never()).insertCourt(any(Court.class));
        }

        @Test
        @DisplayName("Should return bad request when hourly rate is negative")
        void createCourt_WithNegativeHourlyRate_ReturnsBadRequest() throws Exception {
            testCourtRequest.setHourlyRate(new BigDecimal("-100.00"));

            mockMvc.perform(post("/api/courts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isBadRequest());

            verify(courtService, never()).insertCourt(any(Court.class));
        }

        @Test
        @DisplayName("Should return bad request when latitude is out of range")
        void createCourt_WithInvalidLatitude_ReturnsBadRequest() throws Exception {
            testCourtRequest.setLatitude(new BigDecimal("100.0")); // Invalid: > 90

            mockMvc.perform(post("/api/courts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isBadRequest());

            verify(courtService, never()).insertCourt(any(Court.class));
        }

        @Test
        @DisplayName("Should return bad request when longitude is out of range")
        void createCourt_WithInvalidLongitude_ReturnsBadRequest() throws Exception {
            testCourtRequest.setLongitude(new BigDecimal("200.0")); // Invalid: > 180

            mockMvc.perform(post("/api/courts")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isBadRequest());

            verify(courtService, never()).insertCourt(any(Court.class));
        }
    }

    @Nested
    @DisplayName("PUT /api/courts/{id} - Update Court")
    class UpdateCourtTests {

        @Test
        @DisplayName("Should update court successfully with valid request")
        void updateCourt_WithValidRequest_ReturnsUpdatedCourt() throws Exception {
            testCourt.setName("Updated Court Name");
            when(courtService.updateCourt(any(Court.class))).thenReturn(testCourt);

            testCourtRequest.setName("Updated Court Name");

            mockMvc.perform(put("/api/courts/{id}", testCourtId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.details.name").value("Updated Court Name"));

            verify(courtService, times(1)).updateCourt(any(Court.class));
        }

        @Test
        @DisplayName("Should return bad request when updating with invalid data")
        void updateCourt_WithInvalidData_ReturnsBadRequest() throws Exception {
            testCourtRequest.setName(null);

            mockMvc.perform(put("/api/courts/{id}", testCourtId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testCourtRequest)))
                    .andExpect(status().isBadRequest());

            verify(courtService, never()).updateCourt(any(Court.class));
        }
    }

    @Nested
    @DisplayName("DELETE /api/courts/{id} - Delete Court")
    class DeleteCourtTests {

        @Test
        @DisplayName("Should delete court successfully")
        void deleteCourt_WithValidId_ReturnsAccepted() throws Exception {
            doNothing().when(courtService).deleteCourt(testCourtId);

            mockMvc.perform(delete("/api/courts/{id}", testCourtId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("NO_CONTENT"))
                    .andExpect(jsonPath("$.details").value("Court deleted successfully"));

            verify(courtService, times(1)).deleteCourt(testCourtId);
        }
    }

    @Nested
    @DisplayName("GET /api/courts/{courtId} - Get Court Detail")
    class GetCourtDetailTests {

        @Test
        @DisplayName("Should return court detail successfully")
        void getCourtDetail_WithValidId_ReturnsDetail() throws Exception {
            CourtDetailResponse detail = CourtDetailResponse.builder()
                    .id(testCourtId)
                    .ownerUserId(testOwnerId)
                    .name("Test Badminton Court")
                    .fullAddress("123 Test Street, Ward 1, District 1, Ho Chi Minh City")
                    .averageRating(4.5)
                    .reviewCount(12L)
                    .build();

            when(courtQueryService.getCourtDetail(testCourtId)).thenReturn(detail);

            mockMvc.perform(get("/api/courts/{courtId}", testCourtId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("OK"))
                    .andExpect(jsonPath("$.details.id").value(testCourtId.toString()))
                    .andExpect(jsonPath("$.details.name").value("Test Badminton Court"))
                    .andExpect(jsonPath("$.details.reviewCount").value(12));

            verify(courtQueryService).getCourtDetail(testCourtId);
        }
    }

    @Nested
    @DisplayName("GET /api/courts/{courtId}/availability - Get Court Availability")
    class GetCourtAvailabilityTests {

        @Test
        @DisplayName("Should return availability for valid date")
        void getCourtAvailability_WithValidDate_ReturnsSlots() throws Exception {
            CourtSlotResponse slot = CourtSlotResponse.builder()
                    .id("06:00")
                    .time("06:00")
                    .endTime("07:00")
                    .price(new BigDecimal("100000.00"))
                    .status("AVAILABLE")
                    .build();

            CourtAvailabilityResponse availability = CourtAvailabilityResponse.builder()
                    .courtId(testCourtId)
                    .date("2026-03-15")
                    .slots(List.of(slot))
                    .build();

            when(courtQueryService.getAvailability(testCourtId, "2026-03-15"))
                    .thenReturn(availability);

            mockMvc.perform(get("/api/courts/{courtId}/availability", testCourtId)
                            .param("date", "2026-03-15"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("OK"))
                    .andExpect(jsonPath("$.details.courtId").value(testCourtId.toString()))
                    .andExpect(jsonPath("$.details.date").value("2026-03-15"))
                    .andExpect(jsonPath("$.details.slots[0].status").value("AVAILABLE"));

            verify(courtQueryService).getAvailability(testCourtId, "2026-03-15");
        }

        @Test
        @DisplayName("Should return bad request for invalid date format")
        void getCourtAvailability_WithInvalidDate_ReturnsBadRequest() throws Exception {
            mockMvc.perform(get("/api/courts/{courtId}/availability", testCourtId)
                            .param("date", "15-03-2026"))
                    .andExpect(status().isBadRequest());

            verify(courtQueryService, never()).getAvailability(any(), any());
        }
    }

    @Nested
    @DisplayName("GET /api/courts/{courtId}/pricing - Get Court Pricing Detail")
    class GetCourtPricingDetailTests {

        @Test
        @DisplayName("Should return pricing detail successfully")
        void getCourtPricingDetail_WithValidId_ReturnsPricingDetail() throws Exception {
            CourtPricingDetailResponse detail = CourtPricingDetailResponse.builder()
                    .courtId(testCourtId)
                    .courtName("Test Badminton Court")
                    .role("OWNER")
                    .basePrice(new BigDecimal("100000.00"))
                    .openingTime("06:00")
                    .closingTime("22:00")
                    .build();

            when(courtPricingService.getDetail(testCourtId)).thenReturn(detail);

            mockMvc.perform(get("/api/courts/{courtId}/pricing", testCourtId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("OK"))
                    .andExpect(jsonPath("$.details.courtId").value(testCourtId.toString()))
                    .andExpect(jsonPath("$.details.role").value("OWNER"));

            verify(courtPricingService).getDetail(testCourtId);
        }
    }

    @Nested
    @DisplayName("PUT /api/courts/{courtId}/pricing - Save Court Pricing")
    class SaveCourtPricingTests {

        @Test
        @DisplayName("Should save pricing successfully")
        void saveCourtPricing_WithValidRequest_ReturnsSuccessMessage() throws Exception {
            CourtPricingSaveRequest request = new CourtPricingSaveRequest();
            request.setOwnerId(testOwnerId);
            request.setBasePrice(new BigDecimal("120000.00"));
            request.setOpeningTime("06:00");
            request.setClosingTime("22:00");
            request.setPricingRules(List.of());

            mockMvc.perform(put("/api/courts/{courtId}/pricing", testCourtId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("OK"))
                    .andExpect(jsonPath("$.details").value("Court pricing updated successfully"));

            verify(courtPricingService).save(eq(testCourtId), any(CourtPricingSaveRequest.class));
        }
    }


    @Nested
    @DisplayName("GET /api/courts - Get Courts for User")
    class GetCourtsForUserTests {

        @Test
        @DisplayName("Should return list of courts for user")
        void getCourtsForUser_ReturnsCourtList() throws Exception {
            CourtResponse courtView = CourtResponse.builder()
                    .id(testCourtId)
                    .name("Test Badminton Court")
                    .addressLine("123 Test Street")
                    .hourlyRate(new BigDecimal("100000.00"))
                    .amenities(Map.of("parking", true))
                    .rating(4.5)
                    .totalReviews(10L)
                    .build();
            
            PagedResponse<CourtResponse> pagedResponse = PagedResponse.from(
                new org.springframework.data.domain.PageImpl<>(List.of(courtView))
            );

            when(courtService.getCourtsForUser(any(), any(), any(), any(), any(), any(), any())).thenReturn(pagedResponse);

            mockMvc.perform(get("/api/courts")
                        .param("page", "0")
                        .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("OK"))
                    .andExpect(jsonPath("$.details.data").isArray())
                    .andExpect(jsonPath("$.details.data[0].id").value(testCourtId.toString()))
                    .andExpect(jsonPath("$.details.data[0].name").value("Test Badminton Court"))
                    .andExpect(jsonPath("$.details.data[0].rating").value(4.5))
                    .andExpect(jsonPath("$.details.data[0].totalReviews").value(10));

            verify(courtService, times(1)).getCourtsForUser(any(), any(), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Should pass filters to service")
        void getCourtsForUser_WithFilters_PassesFiltersToService() throws Exception {
            PagedResponse<CourtResponse> pagedResponse = PagedResponse.from(
                new org.springframework.data.domain.PageImpl<>(List.of())
            );

            when(courtService.getCourtsForUser(any(), any(), any(), any(), any(), any(), any())).thenReturn(pagedResponse);

            mockMvc.perform(get("/api/courts")
                        .param("keyword", "Badminton")
                        .param("city", "HCM")
                        .param("ward", "Ward1")
                        .param("status", "ACTIVE")
                        .param("minRate", "50000")
                        .param("maxRate", "200000")
                        .param("page", "1")
                        .param("size", "20"))
                    .andExpect(status().isOk());

            // Verify that the service was called with the correct arguments
            verify(courtService).getCourtsForUser(
                eq("Badminton"), 
                eq("HCM"), 
                eq("Ward1"), 
                eq("ACTIVE"), 
                eq(new BigDecimal("50000")),
                eq(new BigDecimal("200000")),
                any(Pageable.class)
            );
        }

        @Test
        @DisplayName("Should return empty list when no courts exist")
        void getCourtsForUser_WhenNoCourts_ReturnsEmptyList() throws Exception {
             PagedResponse<CourtResponse> pagedResponse = PagedResponse.from(
                new org.springframework.data.domain.PageImpl<>(List.of())
            );

            when(courtService.getCourtsForUser(any(), any(), any(), any(), any(), any(), any())).thenReturn(pagedResponse);

            mockMvc.perform(get("/api/courts"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("OK"))
                    .andExpect(jsonPath("$.details.data").isArray())
                    .andExpect(jsonPath("$.details.data").isEmpty());

            verify(courtService, times(1)).getCourtsForUser(any(), any(), any(), any(), any(), any(), any());
        }
    }

    // @Nested
    // @DisplayName("GET /api/courts/owner/{ownerId} - Get Courts for Owner")
    // class GetCourtsForOwnerTests {

    //     @Test
    //     @DisplayName("Should return list of courts for owner")
    //     void getCourtsForOwner_ReturnsCourtList() throws Exception {
    //         CourtResponse courtView = CourtResponse.builder()
    //                 .id(testCourtId)
    //                 .name("Test Badminton Court")
    //                 .addressLine("123 Test Street")
    //                 .hourlyRate(new BigDecimal("100000.00"))
    //                 .openTime("06:00")
    //                 .closeTime("22:00")
    //                 .amenitiesCount(2)
    //                 .rating(4.5)
    //                 .totalReviews(10L)
    //                 .build();

    //         PagedResponse<CourtResponse> pagedResponse = PagedResponse.from(
    //             new org.springframework.data.domain.PageImpl<>(List.of(courtView))
    //         );

    //         when(courtService.getCourtsForOwner(eq(testOwnerId), any(), any(), any(), any(), any())).thenReturn(pagedResponse);

    //         mockMvc.perform(get("/api/courts/owner/{ownerId}", testOwnerId))
    //                 .andExpect(status().isOk())
    //                 .andExpect(jsonPath("$.status").value("OK"))
    //                 .andExpect(jsonPath("$.details.data").isArray())
    //                 .andExpect(jsonPath("$.details.data[0].id").value(testCourtId.toString()))
    //                 .andExpect(jsonPath("$.details.data[0].name").value("Test Badminton Court"))
    //                 .andExpect(jsonPath("$.details.data[0].openTime").value("06:00"))
    //                 .andExpect(jsonPath("$.details.data[0].closeTime").value("22:00"))
    //                 .andExpect(jsonPath("$.details.data[0].amenitiesCount").value(2));

    //         verify(courtService, times(1)).getCourtsForOwner(eq(testOwnerId), any(), any(), any(), any(), any());
    //     }

    //     @Test
    //     @DisplayName("Should pass filters to service")
    //     void getCourtsForOwner_WithFilters_PassesFiltersToService() throws Exception {
    //         PagedResponse<CourtResponse> pagedResponse = PagedResponse.from(
    //             new org.springframework.data.domain.PageImpl<>(List.of())
    //         );

    //         when(courtService.getCourtsForOwner(any(), any(), any(), any(), any(), any())).thenReturn(pagedResponse);

    //         mockMvc.perform(get("/api/courts/owner/{ownerId}", testOwnerId)
    //                     .param("keyword", "Tennis")
    //                     .param("city", "HCM")
    //                     .param("ward", "Ward1")
    //                     .param("status", "INACTIVE")
    //                     .param("page", "0")
    //                     .param("size", "5"))
    //                 .andExpect(status().isOk());

    //         verify(courtService).getCourtsForOwner(
    //             eq(testOwnerId),
    //             eq("Tennis"),
    //             eq("HCM"),
    //             eq("Ward1"),
    //             eq("INACTIVE"),
    //             any(Pageable.class)
    //         );
    //     }

    //     @Test
    //     @DisplayName("Should return empty list when owner has no courts")
    //     void getCourtsForOwner_WhenNoCourts_ReturnsEmptyList() throws Exception {
    //         PagedResponse<CourtResponse> pagedResponse = PagedResponse.from(
    //             new org.springframework.data.domain.PageImpl<>(List.of())
    //         );

    //         when(courtService.getCourtsForOwner(eq(testOwnerId), any(), any(), any(), any(), any())).thenReturn(pagedResponse);

    //         mockMvc.perform(get("/api/courts/owner/{ownerId}", testOwnerId))
    //                 .andExpect(status().isOk())
    //                 .andExpect(jsonPath("$.status").value("OK"))
    //                 .andExpect(jsonPath("$.details.data").isArray())
    //                 .andExpect(jsonPath("$.details.data").isEmpty());

    //         verify(courtService, times(1)).getCourtsForOwner(eq(testOwnerId), any(), any(), any(), any(), any());
    //     }
    // }

    @Nested
    @DisplayName("GET /api/courts/filter-options")
    class GetFilterOptions {
        @Test
        @DisplayName("Should return valid filter options")
        void shouldReturnValidFilterOptions() throws Exception {
            CourtFilterOptionsResponse mockResponse = new CourtFilterOptionsResponse(
                List.of("Ho Chi Minh City"),
                Map.of("Ho Chi Minh City", List.of("District 1")),
                Map.of("Ho Chi Minh City", List.of("Ward 1")),
                List.of("ACTIVE", "INACTIVE", "MAINTENANCE")
            );

            when(courtService.getCourtFilterOptions()).thenReturn(mockResponse);

            mockMvc.perform(get("/api/courts/filter-options"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("200 OK"))
                    .andExpect(jsonPath("$.status").value("OK"))
                    .andExpect(jsonPath("$.details.cities[0]").value("Ho Chi Minh City"))
                    .andExpect(jsonPath("$.details.statuses[0]").value("ACTIVE"));
        }
    }
}