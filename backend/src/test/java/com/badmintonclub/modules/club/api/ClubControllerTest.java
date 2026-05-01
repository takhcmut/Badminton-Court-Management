package com.badmintonclub.modules.club.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManagerFactory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.common.exception.GlobalExceptionHandler;
import com.badmintonclub.common.request.club.ClubUpsertRequest;
import com.badmintonclub.common.response.PageMeta;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.common.response.club.ClubDetailResponse;
import com.badmintonclub.common.response.club.ClubFilterOptionsResponse;
import com.badmintonclub.common.response.club.ClubInvitationResponse;
import com.badmintonclub.common.response.club.ClubSummaryResponse;
import com.badmintonclub.modules.auth.application.CustomUserDetailsService;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.club.application.ClubService;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(ClubController.class)
@AutoConfigureMockMvc(addFilters = false)
class ClubControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ClubService clubService;

    @MockBean
    private CurrentUserFacade currentUserFacade;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @MockBean(name = "entityManagerFactory")
    private EntityManagerFactory entityManagerFactory;

    @Test
    void createClub_ReturnsCreatedWithProfileFields() throws Exception {
        UUID currentUserId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();

        ClubUpsertRequest request = validUpsertRequest();
        ClubDetailResponse response = clubDetail(clubId);

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(clubService.createClub(eq(currentUserId), any(ClubUpsertRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/clubs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("201 CREATED"))
            .andExpect(jsonPath("$.status").value("CREATED"))
            .andExpect(jsonPath("$.details.id").value(clubId.toString()))
            .andExpect(jsonPath("$.details.city").value("Ho Chi Minh"))
            .andExpect(jsonPath("$.details.district").value("District 1"))
            .andExpect(jsonPath("$.details.skillLevel").value("Intermediate"))
            .andExpect(jsonPath("$.details.joinApprovalMode").value("AUTO_APPROVE_ALL"))
            .andExpect(jsonPath("$.details.scheduleText").value("Tue/Thu 19:00-21:00"))
            .andExpect(jsonPath("$.details.contactInfo").value("0909000999"))
            .andExpect(jsonPath("$.details.clubRules").value("Be respectful"))
            .andExpect(jsonPath("$.details.imageUrl").value("https://img.example.com/club.png"));
    }

    @Test
    void createClub_InvalidPayload_ReturnsBadRequest() throws Exception {
        ClubUpsertRequest request = new ClubUpsertRequest();
        request.setName("Club name");
        request.setDescription("Club description");
        request.setCity("Ho Chi Minh");
        request.setDistrict("");
        request.setSkillLevel("");

        mockMvc.perform(post("/api/clubs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateClub_ReturnsUpdatedDetails() throws Exception {
        UUID currentUserId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();

        ClubUpsertRequest request = validUpsertRequest();
        request.setName("Updated Club");
        ClubDetailResponse response = clubDetail(clubId);

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(clubService.updateClub(eq(clubId), eq(currentUserId), any(ClubUpsertRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/clubs/{clubId}", clubId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("200 OK"))
            .andExpect(jsonPath("$.status").value("OK"))
            .andExpect(jsonPath("$.details.id").value(clubId.toString()))
            .andExpect(jsonPath("$.details.locationText").value("District 1, Ho Chi Minh"))
            .andExpect(jsonPath("$.details.joinApprovalMode").value("AUTO_APPROVE_ALL"));

        verify(clubService).updateClub(eq(clubId), eq(currentUserId), any(ClubUpsertRequest.class));
    }

    @Test
    void inviteMember_ReturnsCreatedInvitation() throws Exception {
        UUID currentUserId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();
        UUID invitedUserId = UUID.randomUUID();
        UUID invitationId = UUID.randomUUID();

        ClubInvitationResponse response = ClubInvitationResponse.builder()
            .id(invitationId)
            .clubId(clubId)
            .clubName("Smash Masters")
            .status("INVITED")
            .invitedByName("Manager")
            .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(clubService.inviteMember(eq(clubId), eq(currentUserId), any())).thenReturn(response);

        mockMvc.perform(post("/api/clubs/{clubId}/members", clubId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"" + invitedUserId + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("201 CREATED"))
            .andExpect(jsonPath("$.details.id").value(invitationId.toString()))
            .andExpect(jsonPath("$.details.status").value("INVITED"));
    }

    @Test
    void acceptInvitation_ReturnsAcceptedStatus() throws Exception {
        UUID currentUserId = UUID.randomUUID();
        UUID invitationId = UUID.randomUUID();

        ClubInvitationResponse response = ClubInvitationResponse.builder()
            .id(invitationId)
            .status("ACCEPTED")
            .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(clubService.acceptInvitation(invitationId, currentUserId)).thenReturn(response);

        mockMvc.perform(post("/api/clubs/invitations/{invitationId}/accept", invitationId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("200 OK"))
            .andExpect(jsonPath("$.details.status").value("ACCEPTED"));
    }

    @Test
    void declineInvitation_ReturnsDeclinedStatus() throws Exception {
        UUID currentUserId = UUID.randomUUID();
        UUID invitationId = UUID.randomUUID();

        ClubInvitationResponse response = ClubInvitationResponse.builder()
            .id(invitationId)
            .status("DECLINED")
            .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(clubService.declineInvitation(invitationId, currentUserId)).thenReturn(response);

        mockMvc.perform(post("/api/clubs/invitations/{invitationId}/decline", invitationId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("200 OK"))
            .andExpect(jsonPath("$.details.status").value("DECLINED"));
    }

    @Test
    void getClubDetail_ReturnsDetailForCurrentViewer() throws Exception {
        UUID clubId = UUID.randomUUID();
        UUID viewerId = UUID.randomUUID();

        when(currentUserFacade.getCurrentUserIdOrNull()).thenReturn(viewerId);
        when(clubService.getClubDetail(clubId, viewerId)).thenReturn(clubDetail(clubId));

        mockMvc.perform(get("/api/clubs/{clubId}", clubId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("200 OK"))
            .andExpect(jsonPath("$.details.id").value(clubId.toString()))
            .andExpect(jsonPath("$.details.district").value("District 1"))
            .andExpect(jsonPath("$.details.imageUrl").value("https://img.example.com/club.png"));
    }

    @Test
    void getFilterOptions_ReturnsSkillLevelsAndDistricts() throws Exception {
        UUID viewerId = UUID.randomUUID();
        
        ClubFilterOptionsResponse response = ClubFilterOptionsResponse.builder()
            .skillLevels(List.of("Beginner", "Intermediate", "Advanced"))
            .districts(List.of("District 1", "District 3"))
            .build();

        when(currentUserFacade.getCurrentUserIdOrNull()).thenReturn(viewerId);
        when(clubService.getFilterOptions(viewerId)).thenReturn(response);

        mockMvc.perform(get("/api/clubs/filter-options"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("200 OK"))
            .andExpect(jsonPath("$.details.skillLevels[1]").value("Intermediate"))
            .andExpect(jsonPath("$.details.districts[0]").value("District 1"));
    }

    @Test
    void getExploreClubs_WithFilters_ReturnsPagedResult() throws Exception {
        UUID clubId = UUID.randomUUID();
        UUID viewerId = UUID.randomUUID();
        
        ClubSummaryResponse summary = ClubSummaryResponse.builder()
            .id(clubId)
            .name("Morning Smash")
            .description("Morning players")
            .city("Ho Chi Minh")
            .district("District 7")
            .skillLevel("Intermediate")
            .scheduleText("Mon/Wed/Fri")
            .contactInfo("0909111222")
            .imageUrl("https://img.example.com/1.png")
            .memberCount(10)
            .canManage(false)
            .canEdit(false)
            .build();

        PagedResponse<ClubSummaryResponse> page = new PagedResponse<>(
            List.of(summary),
            new PageMeta(0, 12, 1, 1, false, false)
        );

        when(currentUserFacade.getCurrentUserIdOrNull()).thenReturn(viewerId);
        when(clubService.searchExploreClubs(eq("morning"), eq("Intermediate"), eq("District 7"), eq(viewerId), any()))
            .thenReturn(page);

        mockMvc.perform(get("/api/clubs")
                .param("keyword", "morning")
                .param("skillLevel", "Intermediate")
                .param("district", "District 7")
                .param("page", "0")
                .param("size", "12"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("200 OK"))
            .andExpect(jsonPath("$.details.data[0].id").value(clubId.toString()))
            .andExpect(jsonPath("$.details.data[0].district").value("District 7"))
            .andExpect(jsonPath("$.details.data[0].skillLevel").value("Intermediate"))
            .andExpect(jsonPath("$.details.meta.totalElements").value(1));
    }

    private ClubUpsertRequest validUpsertRequest() {
        ClubUpsertRequest request = new ClubUpsertRequest();
        request.setName("Smash Masters");
        request.setDescription("Weekly training club");
        request.setCity("Ho Chi Minh");
        request.setDistrict("District 1");
        request.setSkillLevel("Intermediate");
        request.setJoinApprovalMode("AUTO_APPROVE_ALL");
        request.setScheduleText("Tue/Thu 19:00-21:00");
        request.setContactInfo("0909000999");
        request.setClubRules("Be respectful");
        request.setImageUrl("https://img.example.com/club.png");
        return request;
    }

    private ClubDetailResponse clubDetail(UUID clubId) {
        return ClubDetailResponse.builder()
            .id(clubId)
            .name("Smash Masters")
            .description("Weekly training club")
            .city("Ho Chi Minh")
            .district("District 1")
            .locationText("District 1, Ho Chi Minh")
            .skillLevel("Intermediate")
            .joinApprovalMode("AUTO_APPROVE_ALL")
            .scheduleText("Tue/Thu 19:00-21:00")
            .contactInfo("0909000999")
            .clubRules("Be respectful")
            .imageUrl("https://img.example.com/club.png")
            .memberCount(1)
            .build();
    }
}