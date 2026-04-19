package com.badmintonclub.modules.staff.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.modules.auth.application.CustomUserDetailsService;
import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.staff.application.AssignCourtStaff;
import com.badmintonclub.modules.staff.application.AssignStaffTag;
import com.badmintonclub.modules.staff.application.DeactivateCourtStaff;
import com.badmintonclub.modules.staff.application.RemoveStaffTag;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
    "vnpay.hash-secret=test-secret",
    "vnpay.tmn-code=test-tmn-code"
})
@AutoConfigureMockMvc(addFilters = false)
class CourtStaffOwnerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AssignCourtStaff assignCourtStaff;

    @MockBean
    private DeactivateCourtStaff deactivateCourtStaff;

    @MockBean
    private AssignStaffTag assignStaffTag;

    @MockBean
    private RemoveStaffTag removeStaffTag;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void assignStaff_ReturnsCreated() throws Exception {
        UUID courtId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        Court court = new Court();
        court.setId(courtId);

        UserEntity user = UserEntity.builder().id(userId).email("staff@example.com").passwordHash("x").build();

        CourtStaffAssignmentEntity assignment = CourtStaffAssignmentEntity.builder()
                .id(assignmentId)
                .court(court)
                .user(user)
                .isActive(true)
                .build();

        when(assignCourtStaff.execute(eq(courtId), eq(actorId), any())).thenReturn(assignment);

        String body = """
                {
                  \"userId\": \"%s\",
                  \"actorId\": \"%s\",
                  \"note\": \"assign now\"
                }
                """.formatted(userId, actorId);

        mockMvc.perform(post("/api/courts/{courtId}/staff-assignments", courtId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("ASSIGN_STAFF_SUCCESS"))
                .andExpect(jsonPath("$.details.assignmentId").value(assignmentId.toString()))
                .andExpect(jsonPath("$.details.courtId").value(courtId.toString()))
                .andExpect(jsonPath("$.details.userId").value(userId.toString()));
    }

    @Test
    void deactivateStaff_ReturnsOk() throws Exception {
        UUID assignmentId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        doNothing().when(deactivateCourtStaff).execute(eq(assignmentId), eq(actorId), eq("inactive"));

        String body = objectMapper.writeValueAsString(java.util.Map.of(
                "actorId", actorId,
                "note", "inactive"
        ));

        mockMvc.perform(patch("/api/courts/staff-assignments/{assignmentId}/deactivate", assignmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("DEACTIVATE_STAFF_SUCCESS"))
                .andExpect(jsonPath("$.details.assignmentId").value(assignmentId.toString()));

        verify(deactivateCourtStaff).execute(assignmentId, actorId, "inactive");
    }

        @Test
        void assignTag_ReturnsCreated() throws Exception {
                UUID assignmentId = UUID.randomUUID();
                UUID tagId = UUID.randomUUID();
                UUID actorId = UUID.randomUUID();

                doNothing().when(assignStaffTag).execute(assignmentId, tagId, actorId);

                String body = objectMapper.writeValueAsString(java.util.Map.of(
                                "tagId", tagId,
                                "actorId", actorId
                ));

                mockMvc.perform(post("/api/courts/staff-assignments/{assignmentId}/tags", assignmentId)
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(body))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code").value("ASSIGN_STAFF_TAG_SUCCESS"))
                                .andExpect(jsonPath("$.details.assignmentId").value(assignmentId.toString()))
                                .andExpect(jsonPath("$.details.tagId").value(tagId.toString()));

                verify(assignStaffTag).execute(assignmentId, tagId, actorId);
        }

        @Test
        void removeTag_ReturnsOk() throws Exception {
                UUID assignmentId = UUID.randomUUID();
                UUID tagId = UUID.randomUUID();
                UUID actorId = UUID.randomUUID();

                doNothing().when(removeStaffTag).execute(assignmentId, tagId, actorId);

                String body = objectMapper.writeValueAsString(java.util.Map.of(
                                "tagId", tagId,
                                "actorId", actorId
                ));

                mockMvc.perform(delete("/api/courts/staff-assignments/{assignmentId}/tags", assignmentId)
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(body))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value("REMOVE_STAFF_TAG_SUCCESS"))
                                .andExpect(jsonPath("$.details.assignmentId").value(assignmentId.toString()))
                                .andExpect(jsonPath("$.details.tagId").value(tagId.toString()));

                verify(removeStaffTag).execute(assignmentId, tagId, actorId);
        }
}
