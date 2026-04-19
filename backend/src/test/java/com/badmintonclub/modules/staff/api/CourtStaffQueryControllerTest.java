package com.badmintonclub.modules.staff.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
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
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.modules.auth.application.CustomUserDetailsService;
import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.staff.application.GetAssignableStaffUsers;
import com.badmintonclub.modules.staff.application.GetCourtStaffAssignments;
import com.badmintonclub.modules.staff.domain.dto.AssignableStaffUserDto;
import com.badmintonclub.modules.staff.domain.dto.CourtStaffAssignmentDto;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
    "vnpay.hash-secret=test-secret",
    "vnpay.tmn-code=test-tmn-code"
})
@AutoConfigureMockMvc(addFilters = false)
class CourtStaffQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GetAssignableStaffUsers getAssignableStaffUsers;

    @MockBean
    private GetCourtStaffAssignments getCourtStaffAssignments;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    // @Test
    // void getStaffUsers_ReturnsItems() throws Exception {
    //     UUID userId = UUID.randomUUID();

    //     AssignableStaffUserDto dto = AssignableStaffUserDto.builder()
    //             .userId(userId)
    //             .fullName("Staff A")
    //             .email("staff@example.com")
    //             .phone("0909000111")
    //             .status("ACTIVE")
    //             .build();

    //     when(getAssignableStaffUsers.execute("staff")).thenReturn(List.of(dto));

    //     mockMvc.perform(get("/api/users/staff").param("keyword", "staff"))
    //             .andExpect(status().isOk())
    //             .andExpect(jsonPath("$.code").value("STAFF_USERS_FETCHED"))
    //             .andExpect(jsonPath("$.details.items[0].userId").value(userId.toString()))
    //             .andExpect(jsonPath("$.details.items[0].email").value("staff@example.com"));
    // }

    @Test
    void getCourtAssignments_ReturnsItems() throws Exception {
        UUID courtId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        CourtStaffAssignmentDto dto = CourtStaffAssignmentDto.builder()
                .assignmentId(assignmentId)
                .userId(userId)
                .fullName("Staff B")
                .email("staffb@example.com")
                .isActive(true)
                .note("weekday")
                .build();

        when(getCourtStaffAssignments.execute(courtId)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/courts/{courtId}/staff-assignments", courtId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COURT_STAFF_ASSIGNMENTS_FETCHED"))
                .andExpect(jsonPath("$.details.courtId").value(courtId.toString()))
                .andExpect(jsonPath("$.details.items[0].assignmentId").value(assignmentId.toString()))
                .andExpect(jsonPath("$.details.items[0].userId").value(userId.toString()));
    }
}
