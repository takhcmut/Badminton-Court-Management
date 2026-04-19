package com.badmintonclub.modules.court.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import java.util.UUID;

import jakarta.persistence.EntityManagerFactory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.modules.auth.application.CustomUserDetailsService;
import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.court.application.CourtScheduleService;

@WebMvcTest(controllers = CourseScheduleController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("CourseScheduleController Tests")
class CourseScheduleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CourtScheduleService courtScheduleService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @MockBean(name = "entityManagerFactory")
    private EntityManagerFactory entityManagerFactory;

    private UUID testScheduleId;

    @BeforeEach
    void setUp() {
        testScheduleId = UUID.randomUUID();
    }

    @Test
    @DisplayName("Should successfully delete course schedule with valid ID")
    void deleteCourtSchedule_WithValidId_ReturnsNoContentEnvelope() throws Exception {
        doNothing().when(courtScheduleService).deleteCourseScheduleById(testScheduleId);

        mockMvc.perform(delete("/api/court-schedule/{id}", testScheduleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("202 ACCEPTED"))
                .andExpect(jsonPath("$.status").value("NO_CONTENT"))
                .andExpect(jsonPath("$.details").value("no content"));

        verify(courtScheduleService, times(1)).deleteCourseScheduleById(testScheduleId);
    }

    @Test
    @DisplayName("Should validate UUID format in path variable")
    void deleteCourtSchedule_WithValidUUID_CallsService() throws Exception {
        UUID validUUID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        doNothing().when(courtScheduleService).deleteCourseScheduleById(validUUID);

        mockMvc.perform(delete("/api/court-schedule/{id}", validUUID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("202 ACCEPTED"));

        verify(courtScheduleService, times(1)).deleteCourseScheduleById(validUUID);
    }

    @Test
    @DisplayName("Should successfully delete when service completes without error")
    void deleteCourtSchedule_Successfully_CompletesDeletion() throws Exception {
        doNothing().when(courtScheduleService).deleteCourseScheduleById(testScheduleId);

        mockMvc.perform(delete("/api/court-schedule/{id}", testScheduleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("202 ACCEPTED"))
                .andExpect(jsonPath("$.status").value("NO_CONTENT"));

        verify(courtScheduleService, times(1)).deleteCourseScheduleById(testScheduleId);
    }

    @Test
    @DisplayName("Should return correct response envelope structure")
    void deleteCourtSchedule_ResponseHasCorrectStructure() throws Exception {
        doNothing().when(courtScheduleService).deleteCourseScheduleById(testScheduleId);

        mockMvc.perform(delete("/api/court-schedule/{id}", testScheduleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").exists())
                .andExpect(jsonPath("$.status").exists())
                .andExpect(jsonPath("$.details").exists());

        verify(courtScheduleService, times(1)).deleteCourseScheduleById(testScheduleId);
    }

    @Test
    @DisplayName("Should handle invalid UUID format gracefully")
    void deleteCourtSchedule_WithInvalidUUID_ReturnsBadRequest() throws Exception {
        String invalidUUID = "not-a-uuid";

        mockMvc.perform(delete("/api/court-schedule/{id}", invalidUUID))
                .andExpect(status().isBadRequest());

        verify(courtScheduleService, times(0)).deleteCourseScheduleById(any());
    }

    @Test
    @DisplayName("Should verify correct response code value")
    void deleteCourtSchedule_VerifyExactCodeValue() throws Exception {
        doNothing().when(courtScheduleService).deleteCourseScheduleById(testScheduleId);

        mockMvc.perform(delete("/api/court-schedule/{id}", testScheduleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("202 ACCEPTED"));

        verify(courtScheduleService, times(1)).deleteCourseScheduleById(testScheduleId);
    }

    @Test
    @DisplayName("Should verify exact status field value")
    void deleteCourtSchedule_VerifyExactStatusValue() throws Exception {
        doNothing().when(courtScheduleService).deleteCourseScheduleById(testScheduleId);

        mockMvc.perform(delete("/api/court-schedule/{id}", testScheduleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NO_CONTENT"));

        verify(courtScheduleService, times(1)).deleteCourseScheduleById(testScheduleId);
    }

    @Test
    @DisplayName("Should verify exact details field value")
    void deleteCourtSchedule_VerifyExactDetailsValue() throws Exception {
        doNothing().when(courtScheduleService).deleteCourseScheduleById(testScheduleId);

        mockMvc.perform(delete("/api/court-schedule/{id}", testScheduleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details").value("no content"));

        verify(courtScheduleService, times(1)).deleteCourseScheduleById(testScheduleId);
    }

    @Test
    @DisplayName("Should not call service when UUID is invalid")
    void deleteCourtSchedule_InvalidUUID_ServiceNotCalled() throws Exception {
        mockMvc.perform(delete("/api/court-schedule/{id}", "invalid"))
                .andExpect(status().isBadRequest());

        verify(courtScheduleService, times(0)).deleteCourseScheduleById(any());
    }

    @Test
    @DisplayName("Should handle empty UUID in path")
    void deleteCourtSchedule_WithMissingId_ReturnsInternalServerError() throws Exception {
        mockMvc.perform(delete("/api/court-schedule/"))
                .andExpect(status().isInternalServerError());

        verify(courtScheduleService, times(0)).deleteCourseScheduleById(any());
    }

    @Test
    @DisplayName("Should verify service is called with correct UUID instance")
    void deleteCourtSchedule_ServiceReceivesExactUUID() throws Exception {
        UUID exactId = UUID.fromString("12345678-1234-1234-1234-123456789012");
        doNothing().when(courtScheduleService).deleteCourseScheduleById(exactId);

        mockMvc.perform(delete("/api/court-schedule/{id}", exactId))
                .andExpect(status().isOk());

        verify(courtScheduleService).deleteCourseScheduleById(exactId);
    }
}
