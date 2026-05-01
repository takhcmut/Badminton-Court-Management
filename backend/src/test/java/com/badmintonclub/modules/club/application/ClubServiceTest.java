package com.badmintonclub.modules.club.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.request.club.ClubInviteMemberRequest;
import com.badmintonclub.common.request.club.ClubJoinRequestCreateRequest;
import com.badmintonclub.common.request.club.ClubUpsertRequest;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.common.response.club.ClubDetailResponse;
import com.badmintonclub.common.response.club.ClubFilterOptionsResponse;
import com.badmintonclub.common.response.club.ClubInvitationResponse;
import com.badmintonclub.common.response.club.ClubJoinRequestResponse;
import com.badmintonclub.common.response.club.ClubSummaryResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.club.domain.model.ClubInvitationStatus;
import com.badmintonclub.modules.club.domain.model.ClubJoinApprovalMode;
import com.badmintonclub.modules.club.domain.model.ClubJoinRequestStatus;
import com.badmintonclub.modules.club.domain.model.ClubMemberRole;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubInvitationEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubJoinRequestEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubMemberEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubInvitationRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubJoinRequestRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubMemberRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubMemberViewProjection;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubSummaryProjection;
import com.badmintonclub.modules.notification.provider.NotificationSender;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClubService Unit Tests")
class ClubServiceTest {

    @Mock
    private ClubRepository clubRepository;

    @Mock
    private ClubMemberRepository clubMemberRepository;

    @Mock
    private ClubInvitationRepository clubInvitationRepository;

    @Mock
    private ClubJoinRequestRepository clubJoinRequestRepository;

    @Mock
    private ClubAccessService clubAccessService;

    @Mock
    private ClubRoleSyncService clubRoleSyncService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DomainEventBus domainEventBus;

    @Mock
    private NotificationSender notificationSender;

    @InjectMocks
    private ClubService clubService;
    @Test
    @DisplayName("createClub should persist and return the new profile fields")
    void createClub_ShouldPersistAndReturnProfileFields() {
        UUID currentUserId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();

        ClubUpsertRequest request = validUpsertRequest();
        request.setName("  Smash Masters  ");
        request.setDescription("  Weekly training club  ");
        request.setCity("  Ho Chi Minh  ");
        request.setDistrict("  District 1  ");
        request.setScheduleText("  Tue/Thu 19:00-21:00  ");
        request.setContactInfo("  +84 900 000 001  ");
        request.setClubRules("  Be on time  ");
        request.setImageUrl("  https://img.example.com/club.png  ");

        ClubEntity savedClub = ClubEntity.builder()
            .id(clubId)
            .name("Smash Masters")
            .description("Weekly training club")
            .leaderUserId(currentUserId)
            .city("Ho Chi Minh")
            .district("District 1")
            .skillLevel("Intermediate")
            .scheduleText("Tue/Thu 19:00-21:00")
            .contactInfo("+84 900 000 001")
            .clubRules("Be on time")
            .imageUrl("https://img.example.com/club.png")
            .isActive(true)
            .build();

        ClubMemberViewProjection memberView = projectionMember(
            currentUserId,
            "Club Leader",
            "leader@example.com",
            "ADMIN",
            Instant.parse("2026-04-10T12:00:00Z")
        );

        when(clubRepository.save(any(ClubEntity.class))).thenReturn(savedClub);
        when(clubMemberRepository.existsByClubIdAndUserIdAndRoleAndIsActiveTrue(
            eq(clubId),
            eq(currentUserId),
            eq(ClubMemberRole.ADMIN)
        )).thenReturn(false);
        when(clubMemberRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
        when(clubMemberRepository.save(any(ClubMemberEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        when(clubMemberRepository.findActiveMemberViews(clubId)).thenReturn(List.of(memberView));

        ClubDetailResponse result = clubService.createClub(currentUserId, request);

        ArgumentCaptor<ClubEntity> clubCaptor = ArgumentCaptor.forClass(ClubEntity.class);
        verify(clubRepository).save(clubCaptor.capture());

        ClubEntity persisted = clubCaptor.getValue();
        assertThat(persisted.getName()).isEqualTo("Smash Masters");
        assertThat(persisted.getDescription()).isEqualTo("Weekly training club");
        assertThat(persisted.getCity()).isEqualTo("Ho Chi Minh");
        assertThat(persisted.getDistrict()).isEqualTo("District 1");
        assertThat(persisted.getSkillLevel()).isEqualTo("Intermediate");
        assertThat(persisted.getScheduleText()).isEqualTo("Tue/Thu 19:00-21:00");
        assertThat(persisted.getContactInfo()).isEqualTo("+84 900 000 001");
        assertThat(persisted.getClubRules()).isEqualTo("Be on time");
        assertThat(persisted.getImageUrl()).isEqualTo("https://img.example.com/club.png");

        assertThat(result.getId()).isEqualTo(clubId);
        assertThat(result.getCity()).isEqualTo("Ho Chi Minh");
        assertThat(result.getDistrict()).isEqualTo("District 1");
        assertThat(result.getLocationText()).isEqualTo("District 1, Ho Chi Minh");
        assertThat(result.getSkillLevel()).isEqualTo("Intermediate");
        assertThat(result.getScheduleText()).isEqualTo("Tue/Thu 19:00-21:00");
        assertThat(result.getContactInfo()).isEqualTo("+84 900 000 001");
        assertThat(result.getClubRules()).isEqualTo("Be on time");
        assertThat(result.getImageUrl()).isEqualTo("https://img.example.com/club.png");

        verify(clubRoleSyncService).syncClubRoles(currentUserId);
    }

    @Test
    @DisplayName("createClub should reject invalid skill level")
    void createClub_InvalidSkillLevel_ShouldThrowBadRequest() {
        ClubUpsertRequest request = validUpsertRequest();
        request.setSkillLevel("Pro");

        assertThatThrownBy(() -> clubService.createClub(UUID.randomUUID(), request))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("Invalid skill level");

        verify(clubRepository, never()).save(any(ClubEntity.class));
    }

    @Test
    @DisplayName("createClub should persist explicit join approval mode")
    void createClub_WithJoinApprovalMode_ShouldPersistMode() {
        UUID currentUserId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();

        ClubUpsertRequest request = validUpsertRequest();
        request.setJoinApprovalMode("AUTO_APPROVE_ALL");

        ClubEntity savedClub = ClubEntity.builder()
            .id(clubId)
            .name("Club Name")
            .description("Club Description")
            .leaderUserId(currentUserId)
            .city("Ho Chi Minh")
            .district("District 1")
            .skillLevel("Intermediate")
            .joinApprovalMode(ClubJoinApprovalMode.AUTO_APPROVE_ALL)
            .isActive(true)
            .build();

        when(clubRepository.save(any(ClubEntity.class))).thenReturn(savedClub);
        when(clubMemberRepository.existsByClubIdAndUserIdAndRoleAndIsActiveTrue(
            eq(clubId),
            eq(currentUserId),
            eq(ClubMemberRole.ADMIN)
        )).thenReturn(false);
        when(clubMemberRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
        when(clubMemberRepository.save(any(ClubMemberEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        when(clubMemberRepository.findActiveMemberViews(clubId)).thenReturn(List.of());

        ClubDetailResponse result = clubService.createClub(currentUserId, request);

        ArgumentCaptor<ClubEntity> clubCaptor = ArgumentCaptor.forClass(ClubEntity.class);
        verify(clubRepository).save(clubCaptor.capture());

        assertThat(clubCaptor.getValue().getJoinApprovalMode()).isEqualTo(ClubJoinApprovalMode.AUTO_APPROVE_ALL);
        assertThat(result.getJoinApprovalMode()).isEqualTo("AUTO_APPROVE_ALL");
    }

    @Test
    @DisplayName("updateClub should reject invalid join approval mode")
    void updateClub_InvalidJoinApprovalMode_ShouldThrowBadRequest() {
        UUID currentUserId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();

        ClubEntity existingClub = ClubEntity.builder()
            .id(clubId)
            .leaderUserId(currentUserId)
            .name("Old")
            .description("Old")
            .skillLevel("Intermediate")
            .joinApprovalMode(ClubJoinApprovalMode.MANUAL)
            .isActive(true)
            .build();

        ClubUpsertRequest request = validUpsertRequest();
        request.setJoinApprovalMode("NOT_A_VALID_MODE");

        when(clubRepository.findByIdForUpdate(clubId)).thenReturn(Optional.of(existingClub));

        assertThatThrownBy(() -> clubService.updateClub(clubId, currentUserId, request))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("Invalid join approval mode");

        verify(clubRepository, never()).save(any(ClubEntity.class));
    }

    @Test
    @DisplayName("requestToJoin should auto approve when club mode is AUTO_APPROVE_ALL")
    void requestToJoin_AutoApproveAll_ShouldApproveImmediately() {
        UUID clubId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();
        UUID leaderUserId = UUID.randomUUID();

        ClubEntity club = ClubEntity.builder()
            .id(clubId)
            .name("Auto Approve Club")
            .leaderUserId(leaderUserId)
            .skillLevel("Beginner")
            .joinApprovalMode(ClubJoinApprovalMode.AUTO_APPROVE_ALL)
            .isActive(true)
            .build();

        ClubJoinRequestCreateRequest request = new ClubJoinRequestCreateRequest();
        request.setMessage("Please let me join");

        when(clubAccessService.getActiveClubOrThrow(clubId)).thenReturn(club);

        when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, currentUserId)).thenReturn(Optional.empty());
        when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.INVITED))
            .thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.DECLINED))
            .thenReturn(Optional.empty());

        when(clubMemberRepository.save(any(ClubMemberEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        when(clubJoinRequestRepository.save(any(ClubJoinRequestEntity.class))).thenAnswer(invocation -> {
            ClubJoinRequestEntity entity = invocation.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(UUID.randomUUID());
            }
            return entity;
        });

        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(UserEntity.builder()
            .id(currentUserId)
            .email("joiner@example.com")
            .fullName("Joiner User")
            .passwordHash("hash")
            .build()));

        ClubJoinRequestResponse response = clubService.requestToJoin(clubId, currentUserId, request);

        assertThat(response.getUserId()).isEqualTo(currentUserId);

        ArgumentCaptor<ClubJoinRequestEntity> joinCaptor = ArgumentCaptor.forClass(ClubJoinRequestEntity.class);
        verify(clubJoinRequestRepository).save(joinCaptor.capture());
        assertThat(joinCaptor.getValue().getStatus()).isEqualTo(ClubJoinRequestStatus.APPROVED);
        assertThat(joinCaptor.getValue().getReviewedBy()).isEqualTo(leaderUserId);

        verify(clubRoleSyncService).syncClubRoles(currentUserId);
        verify(domainEventBus).publish(any());
    }

    @Test
    @DisplayName("inviteMember should create invitation and send notification")
    void inviteMember_ShouldCreateInvitationAndSendNotification() {
        UUID clubId = UUID.randomUUID();
        UUID managerUserId = UUID.randomUUID();
        UUID invitedUserId = UUID.randomUUID();

        ClubEntity club = ClubEntity.builder()
            .id(clubId)
            .name("Invite Club")
            .leaderUserId(managerUserId)
            .city("Da Nang")
            .district("Hai Chau")
            .isActive(true)
            .build();

        ClubInviteMemberRequest request = new ClubInviteMemberRequest();
        request.setUserId(invitedUserId);

        when(clubAccessService.getActiveClubOrThrow(clubId)).thenReturn(club);
        when(userRepository.findById(invitedUserId)).thenReturn(Optional.of(UserEntity.builder()
            .id(invitedUserId)
            .email("invitee@example.com")
            .fullName("Invitee")
            .passwordHash("hash")
            .build()));
        when(userRepository.findById(managerUserId)).thenReturn(Optional.of(UserEntity.builder()
            .id(managerUserId)
            .email("manager@example.com")
            .fullName("Manager")
            .passwordHash("hash")
            .build()));

        when(clubMemberRepository.existsByClubIdAndUserIdAndIsActiveTrue(clubId, invitedUserId)).thenReturn(false);
        when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, invitedUserId)).thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserId(clubId, invitedUserId)).thenReturn(Optional.empty());
        when(clubInvitationRepository.save(any(ClubInvitationEntity.class))).thenAnswer(invocation -> {
            ClubInvitationEntity entity = invocation.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(UUID.randomUUID());
            }
            return entity;
        });

        ClubInvitationResponse response = clubService.inviteMember(clubId, managerUserId, request);

        assertThat(response.getClubId()).isEqualTo(clubId);
        assertThat(response.getStatus()).isEqualTo("INVITED");

        ArgumentCaptor<ClubInvitationEntity> invitationCaptor = ArgumentCaptor.forClass(ClubInvitationEntity.class);
        verify(clubInvitationRepository).save(invitationCaptor.capture());
        assertThat(invitationCaptor.getValue().getStatus()).isEqualTo(ClubInvitationStatus.INVITED);
        assertThat(invitationCaptor.getValue().getInvitedByUserId()).isEqualTo(managerUserId);

        verify(notificationSender).send(any());
    }

    @Test
    @DisplayName("updateClub should update profile fields and return updated detail")
    void updateClub_ShouldUpdateProfileFields() {
        UUID currentUserId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();

        ClubEntity existingClub = ClubEntity.builder()
            .id(clubId)
            .name("Old Name")
            .description("Old Description")
            .leaderUserId(currentUserId)
            .city("Old City")
            .district("Old District")
            .skillLevel("Beginner")
            .scheduleText("Old schedule")
            .contactInfo("Old contact")
            .clubRules("Old rules")
            .imageUrl("https://old.example.com/image.png")
            .isActive(true)
            .build();

        ClubUpsertRequest request = validUpsertRequest();
        request.setName("  New Name  ");
        request.setDescription("  New Description  ");
        request.setCity("  Da Nang  ");
        request.setDistrict("  Hai Chau  ");
        request.setSkillLevel("Advanced");
        request.setScheduleText("  Sat 7AM  ");
        request.setContactInfo("  contact@club.vn  ");
        request.setClubRules("  Bring your own racket  ");
        request.setImageUrl("  https://new.example.com/club.png  ");

        when(clubRepository.findByIdForUpdate(clubId)).thenReturn(Optional.of(existingClub));
        when(clubRepository.save(existingClub)).thenReturn(existingClub);
        when(clubMemberRepository.findActiveMemberViews(clubId)).thenReturn(List.of());
        when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, currentUserId)).thenReturn(Optional.empty());
        when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.INVITED))
            .thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.DECLINED))
            .thenReturn(Optional.empty());

        ClubDetailResponse result = clubService.updateClub(clubId, currentUserId, request);

        verify(clubAccessService).assertNotStaff(currentUserId);
        verify(clubAccessService).assertCanAdminClub(currentUserId, clubId);
        assertThat(existingClub.getName()).isEqualTo("New Name");
        assertThat(existingClub.getDescription()).isEqualTo("New Description");
        assertThat(existingClub.getCity()).isEqualTo("Da Nang");
        assertThat(existingClub.getDistrict()).isEqualTo("Hai Chau");
        assertThat(existingClub.getSkillLevel()).isEqualTo("Advanced");
        assertThat(existingClub.getScheduleText()).isEqualTo("Sat 7AM");
        assertThat(existingClub.getContactInfo()).isEqualTo("contact@club.vn");
        assertThat(existingClub.getClubRules()).isEqualTo("Bring your own racket");
        assertThat(existingClub.getImageUrl()).isEqualTo("https://new.example.com/club.png");

        assertThat(result.getName()).isEqualTo("New Name");
        assertThat(result.getDistrict()).isEqualTo("Hai Chau");
        assertThat(result.getSkillLevel()).isEqualTo("Advanced");
    }

    @Test
    @DisplayName("getFilterOptions should return skill levels and districts")
    void getFilterOptions_ShouldReturnRepositoryValues() {
        UUID viewerUserId = UUID.randomUUID();
        
        when(clubRepository.findSkillLevelOptions()).thenReturn(List.of("Beginner", "Advanced"));
        when(clubRepository.findDistrictOptions()).thenReturn(List.of("District 1", "District 3"));

        ClubFilterOptionsResponse response = clubService.getFilterOptions(viewerUserId);

        assertThat(response.getSkillLevels()).containsExactly("Beginner", "Advanced");
        assertThat(response.getDistricts()).containsExactly("District 1", "District 3");
    }

    @Test
    @DisplayName("searchExploreClubs should map projection fields including district and skill level")
    void searchExploreClubs_ShouldMapProjectionFields() {
        UUID viewerUserId = UUID.randomUUID();
        
        ClubSummaryProjection projection = projectionSummary(
            UUID.randomUUID(),
            "Morning Smash",
            "Morning players",
            "Ho Chi Minh",
            "District 7",
            "Intermediate",
            "Mon/Wed/Fri",
            "0909000999",
            "https://img.example.com/1.png",
            8L
        );

        Page<ClubSummaryProjection> page = new PageImpl<>(List.of(projection), PageRequest.of(0, 12), 1);

        when(clubRepository.searchExploreClubs(
            eq("morning"),
            eq("Intermediate"),
            eq("District 7"),
            any(PageRequest.class)
        )).thenReturn(page);

        PagedResponse<ClubSummaryResponse> response = clubService.searchExploreClubs(
            "morning",
            "Intermediate",
            "District 7",
            viewerUserId,
            PageRequest.of(0, 12)
        );

        assertThat(response.getData()).hasSize(1);
        ClubSummaryResponse item = response.getData().get(0);
        assertThat(item.getName()).isEqualTo("Morning Smash");
        assertThat(item.getDistrict()).isEqualTo("District 7");
        assertThat(item.getSkillLevel()).isEqualTo("Intermediate");
        assertThat(item.getScheduleText()).isEqualTo("Mon/Wed/Fri");
        assertThat(item.getContactInfo()).isEqualTo("0909000999");
        assertThat(item.getImageUrl()).isEqualTo("https://img.example.com/1.png");
        assertThat(item.getMemberCount()).isEqualTo(8L);
        assertThat(response.getMeta().getTotalElements()).isEqualTo(1);
    }

    private ClubUpsertRequest validUpsertRequest() {
        ClubUpsertRequest request = new ClubUpsertRequest();
        request.setName("Club Name");
        request.setDescription("Club Description");
        request.setCity("Ho Chi Minh");
        request.setDistrict("District 1");
        request.setSkillLevel("Intermediate");
        request.setScheduleText("Tue 19:00");
        request.setContactInfo("0123456789");
        request.setClubRules("Respect all members");
        request.setImageUrl("https://img.example.com/c.png");
        return request;
    }

    private ClubMemberViewProjection projectionMember(
        UUID userId,
        String fullName,
        String email,
        String role,
        Instant joinedAt
    ) {
        return new ClubMemberViewProjection() {
            @Override
            public UUID getUserId() {
                return userId;
            }

            @Override
            public String getFullName() {
                return fullName;
            }

            @Override
            public String getEmail() {
                return email;
            }

            @Override
            public String getRole() {
                return role;
            }

            @Override
            public Instant getJoinedAt() {
                return joinedAt;
            }
        };
    }

    private ClubSummaryProjection projectionSummary(
        UUID id,
        String name,
        String description,
        String city,
        String district,
        String skillLevel,
        String scheduleText,
        String contactInfo,
        String imageUrl,
        Long memberCount
    ) {
        return new ClubSummaryProjection() {
            @Override
            public UUID getId() {
                return id;
            }

            @Override
            public String getName() {
                return name;
            }

            @Override
            public String getDescription() {
                return description;
            }

            @Override
            public String getCity() {
                return city;
            }

            @Override
            public String getDistrict() {
                return district;
            }

            @Override
            public String getSkillLevel() {
                return skillLevel;
            }

            @Override
            public String getScheduleText() {
                return scheduleText;
            }

            @Override
            public String getContactInfo() {
                return contactInfo;
            }

            @Override
            public String getImageUrl() {
                return imageUrl;
            }

            @Override
            public Long getMemberCount() {
                return memberCount;
            }
        };
    }
}
//         UUID currentUserId = UUID.randomUUID();
//         UUID clubId = UUID.randomUUID();

//         ClubUpsertRequest request = validUpsertRequest();
//         request.setName("  Smash Masters  ");
//         request.setDescription("  Weekly training club  ");
//         request.setCity("  Ho Chi Minh  ");
//         request.setDistrict("  District 1  ");
//         request.setScheduleText("  Tue/Thu 19:00-21:00  ");
//         request.setContactInfo("  +84 900 000 001  ");
//         request.setClubRules("  Be on time  ");
//         request.setImageUrl("  https://img.example.com/club.png  ");

//         ClubEntity savedClub = ClubEntity.builder()
//             .id(clubId)
//             .name("Smash Masters")
//             .description("Weekly training club")
//             .leaderUserId(currentUserId)
//             .city("Ho Chi Minh")
//             .district("District 1")
//             .skillLevel("Intermediate")
//             .scheduleText("Tue/Thu 19:00-21:00")
//             .contactInfo("+84 900 000 001")
//             .clubRules("Be on time")
//             .imageUrl("https://img.example.com/club.png")
//             .isActive(true)
//             .build();

//         ClubMemberViewProjection memberView = projectionMember(
//             currentUserId,
//             "Club Leader",
//             "leader@example.com",
//             "LEADER",
//             Instant.parse("2026-04-10T12:00:00Z")
//         );

//         when(clubRepository.save(any(ClubEntity.class))).thenReturn(savedClub);
//         when(clubMemberRepository.existsByClubIdAndUserIdAndRoleAndIsActiveTrue(
//             eq(clubId),
//             eq(currentUserId),
//             eq(ClubMemberRole.LEADER)
//         )).thenReturn(false);
//         when(clubMemberRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubMemberRepository.save(any(ClubMemberEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

//         when(clubMemberRepository.findActiveMemberViews(clubId)).thenReturn(List.of(memberView));
//         when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.INVITED))
//             .thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.DECLINED))
//             .thenReturn(Optional.empty());
//         when(clubAccessService.canManageClub(currentUserId, clubId)).thenReturn(true);

//         ClubDetailResponse result = clubService.createClub(currentUserId, request);

//         ArgumentCaptor<ClubEntity> clubCaptor = ArgumentCaptor.forClass(ClubEntity.class);
//         verify(clubRepository).save(clubCaptor.capture());

//         ClubEntity persisted = clubCaptor.getValue();
//         assertThat(persisted.getName()).isEqualTo("Smash Masters");
//         assertThat(persisted.getDescription()).isEqualTo("Weekly training club");
//         assertThat(persisted.getCity()).isEqualTo("Ho Chi Minh");
//         assertThat(persisted.getDistrict()).isEqualTo("District 1");
//         assertThat(persisted.getSkillLevel()).isEqualTo("Intermediate");
//         assertThat(persisted.getScheduleText()).isEqualTo("Tue/Thu 19:00-21:00");
//         assertThat(persisted.getContactInfo()).isEqualTo("+84 900 000 001");
//         assertThat(persisted.getClubRules()).isEqualTo("Be on time");
//         assertThat(persisted.getImageUrl()).isEqualTo("https://img.example.com/club.png");

//         assertThat(result.getId()).isEqualTo(clubId);
//         assertThat(result.getCity()).isEqualTo("Ho Chi Minh");
//         assertThat(result.getDistrict()).isEqualTo("District 1");
//         assertThat(result.getLocationText()).isEqualTo("District 1, Ho Chi Minh");
//         assertThat(result.getSkillLevel()).isEqualTo("Intermediate");
//         assertThat(result.getScheduleText()).isEqualTo("Tue/Thu 19:00-21:00");
//         assertThat(result.getContactInfo()).isEqualTo("+84 900 000 001");
//         assertThat(result.getClubRules()).isEqualTo("Be on time");
//         assertThat(result.getImageUrl()).isEqualTo("https://img.example.com/club.png");

//         verify(clubRoleSyncService).syncClubRoles(currentUserId);
//     }

//     @Test
//     @DisplayName("createClub should reject invalid skill level")
//     void createClub_InvalidSkillLevel_ShouldThrowBadRequest() {
//         ClubUpsertRequest request = validUpsertRequest();
//         request.setSkillLevel("Pro");

//         assertThatThrownBy(() -> clubService.createClub(UUID.randomUUID(), request))
//             .isInstanceOf(BadRequestException.class)
//             .hasMessageContaining("Invalid skill level");

//         verify(clubRepository, never()).save(any(ClubEntity.class));
//     }

//     @Test
//     @DisplayName("createClub should persist explicit join approval mode")
//     void createClub_WithJoinApprovalMode_ShouldPersistMode() {
//         UUID currentUserId = UUID.randomUUID();
//         UUID clubId = UUID.randomUUID();

//         ClubUpsertRequest request = validUpsertRequest();
//         request.setJoinApprovalMode("AUTO_APPROVE_ALL");

//         ClubEntity savedClub = ClubEntity.builder()
//             .id(clubId)
//             .name("Club Name")
//             .description("Club Description")
//             .leaderUserId(currentUserId)
//             .city("Ho Chi Minh")
//             .district("District 1")
//             .skillLevel("Intermediate")
//             .joinApprovalMode(ClubJoinApprovalMode.AUTO_APPROVE_ALL)
//             .isActive(true)
//             .build();

//         when(clubRepository.save(any(ClubEntity.class))).thenReturn(savedClub);
//         when(clubMemberRepository.existsByClubIdAndUserIdAndRoleAndIsActiveTrue(
//             eq(clubId),
//             eq(currentUserId),
//             eq(ClubMemberRole.LEADER)
//         )).thenReturn(false);
//         when(clubMemberRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubMemberRepository.save(any(ClubMemberEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

//         when(clubMemberRepository.findActiveMemberViews(clubId)).thenReturn(List.of());
//         when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.INVITED))
//             .thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.DECLINED))
//             .thenReturn(Optional.empty());
//         when(clubAccessService.canManageClub(currentUserId, clubId)).thenReturn(true);

//         ClubDetailResponse result = clubService.createClub(currentUserId, request);

//         ArgumentCaptor<ClubEntity> clubCaptor = ArgumentCaptor.forClass(ClubEntity.class);
//         verify(clubRepository).save(clubCaptor.capture());

//         assertThat(clubCaptor.getValue().getJoinApprovalMode()).isEqualTo(ClubJoinApprovalMode.AUTO_APPROVE_ALL);
//         assertThat(result.getJoinApprovalMode()).isEqualTo("AUTO_APPROVE_ALL");
//     }

//     @Test
//     @DisplayName("updateClub should reject invalid join approval mode")
//     void updateClub_InvalidJoinApprovalMode_ShouldThrowBadRequest() {
//         UUID currentUserId = UUID.randomUUID();
//         UUID clubId = UUID.randomUUID();

//         ClubEntity existingClub = ClubEntity.builder()
//             .id(clubId)
//             .leaderUserId(currentUserId)
//             .name("Old")
//             .description("Old")
//             .skillLevel("Intermediate")
//             .joinApprovalMode(ClubJoinApprovalMode.MANUAL)
//             .isActive(true)
//             .build();

//         ClubUpsertRequest request = validUpsertRequest();
//         request.setJoinApprovalMode("NOT_A_VALID_MODE");

//         when(clubRepository.findByIdForUpdate(clubId)).thenReturn(Optional.of(existingClub));

//         assertThatThrownBy(() -> clubService.updateClub(clubId, currentUserId, request))
//             .isInstanceOf(BadRequestException.class)
//             .hasMessageContaining("Invalid join approval mode");

//         verify(clubRepository, never()).save(any(ClubEntity.class));
//     }

//     @Test
//     @DisplayName("requestToJoin should auto approve when club mode is AUTO_APPROVE_ALL")
//     void requestToJoin_AutoApproveAll_ShouldApproveImmediately() {
//         UUID clubId = UUID.randomUUID();
//         UUID currentUserId = UUID.randomUUID();
//         UUID leaderUserId = UUID.randomUUID();

//         ClubEntity club = ClubEntity.builder()
//             .id(clubId)
//             .name("Auto Approve Club")
//             .leaderUserId(leaderUserId)
//             .skillLevel("Beginner")
//             .joinApprovalMode(ClubJoinApprovalMode.AUTO_APPROVE_ALL)
//             .isActive(true)
//             .build();

//         ClubJoinRequestCreateRequest request = new ClubJoinRequestCreateRequest();
//         request.setMessage("Please let me join");

//         when(clubAccessService.getActiveClubOrThrow(clubId)).thenReturn(club);
//         when(clubAccessService.canManageClub(currentUserId, clubId)).thenReturn(false);

//         when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.INVITED))
//             .thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.DECLINED))
//             .thenReturn(Optional.empty());

//         when(clubMemberRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubMemberRepository.save(any(ClubMemberEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

//         when(clubJoinRequestRepository.save(any(ClubJoinRequestEntity.class))).thenAnswer(invocation -> {
//             ClubJoinRequestEntity entity = invocation.getArgument(0);
//             if (entity.getId() == null) {
//                 entity.setId(UUID.randomUUID());
//             }
//             return entity;
//         });

//         when(userRepository.findById(currentUserId)).thenReturn(Optional.of(UserEntity.builder()
//             .id(currentUserId)
//             .email("joiner@example.com")
//             .fullName("Joiner User")
//             .passwordHash("hash")
//             .build()));

//         ClubJoinRequestResponse response = clubService.requestToJoin(clubId, currentUserId, request);

//         assertThat(response.getUserId()).isEqualTo(currentUserId);

//         ArgumentCaptor<ClubJoinRequestEntity> joinCaptor = ArgumentCaptor.forClass(ClubJoinRequestEntity.class);
//         verify(clubJoinRequestRepository).save(joinCaptor.capture());
//         assertThat(joinCaptor.getValue().getStatus()).isEqualTo(ClubJoinRequestStatus.APPROVED);
//         assertThat(joinCaptor.getValue().getReviewedBy()).isEqualTo(leaderUserId);

//         verify(clubRoleSyncService).syncClubRoles(currentUserId);
//         verify(domainEventBus).publish(any());
//         verify(notificationSender, never()).send(any());
//     }

//     @Test
//     @DisplayName("inviteMember should create invitation and send notification")
//     void inviteMember_ShouldCreateInvitationAndSendNotification() {
//         UUID clubId = UUID.randomUUID();
//         UUID managerUserId = UUID.randomUUID();
//         UUID invitedUserId = UUID.randomUUID();

//         ClubEntity club = ClubEntity.builder()
//             .id(clubId)
//             .name("Invite Club")
//             .leaderUserId(managerUserId)
//             .city("Da Nang")
//             .district("Hai Chau")
//             .isActive(true)
//             .build();

//         ClubInviteMemberRequest request = new ClubInviteMemberRequest();
//         request.setUserId(invitedUserId);

//         when(clubAccessService.getActiveClubOrThrow(clubId)).thenReturn(club);
//         when(userRepository.findById(invitedUserId)).thenReturn(Optional.of(UserEntity.builder()
//             .id(invitedUserId)
//             .email("invitee@example.com")
//             .fullName("Invitee")
//             .passwordHash("hash")
//             .build()));
//         when(userRepository.findById(managerUserId)).thenReturn(Optional.of(UserEntity.builder()
//             .id(managerUserId)
//             .email("manager@example.com")
//             .fullName("Manager")
//             .passwordHash("hash")
//             .build()));

//         when(clubMemberRepository.existsByClubIdAndUserIdAndIsActiveTrue(clubId, invitedUserId)).thenReturn(false);
//         when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, invitedUserId)).thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserId(clubId, invitedUserId)).thenReturn(Optional.empty());
//         when(clubInvitationRepository.save(any(ClubInvitationEntity.class))).thenAnswer(invocation -> {
//             ClubInvitationEntity entity = invocation.getArgument(0);
//             if (entity.getId() == null) {
//                 entity.setId(UUID.randomUUID());
//             }
//             return entity;
//         });

//         ClubInvitationResponse response = clubService.inviteMember(clubId, managerUserId, request);

//         assertThat(response.getClubId()).isEqualTo(clubId);
//         assertThat(response.getStatus()).isEqualTo("INVITED");

//         ArgumentCaptor<ClubInvitationEntity> invitationCaptor = ArgumentCaptor.forClass(ClubInvitationEntity.class);
//         verify(clubInvitationRepository).save(invitationCaptor.capture());
//         assertThat(invitationCaptor.getValue().getStatus()).isEqualTo(ClubInvitationStatus.INVITED);
//         assertThat(invitationCaptor.getValue().getInvitedByUserId()).isEqualTo(managerUserId);

//         verify(notificationSender).send(any());
//     }

//     @Test
//     @DisplayName("updateClub should update profile fields and return updated detail")
//     void updateClub_ShouldUpdateProfileFields() {
//         UUID currentUserId = UUID.randomUUID();
//         UUID clubId = UUID.randomUUID();

//         ClubEntity existingClub = ClubEntity.builder()
//             .id(clubId)
//             .name("Old Name")
//             .description("Old Description")
//             .leaderUserId(currentUserId)
//             .city("Old City")
//             .district("Old District")
//             .skillLevel("Beginner")
//             .scheduleText("Old schedule")
//             .contactInfo("Old contact")
//             .clubRules("Old rules")
//             .imageUrl("https://old.example.com/image.png")
//             .isActive(true)
//             .build();

//         ClubUpsertRequest request = validUpsertRequest();
//         request.setName("  New Name  ");
//         request.setDescription("  New Description  ");
//         request.setCity("  Da Nang  ");
//         request.setDistrict("  Hai Chau  ");
//         request.setSkillLevel("Advanced");
//         request.setScheduleText("  Sat 7AM  ");
//         request.setContactInfo("  contact@club.vn  ");
//         request.setClubRules("  Bring your own racket  ");
//         request.setImageUrl("  https://new.example.com/club.png  ");

//         when(clubRepository.findByIdForUpdate(clubId)).thenReturn(Optional.of(existingClub));
//         when(clubRepository.save(existingClub)).thenReturn(existingClub);
//         when(clubMemberRepository.findActiveMemberViews(clubId)).thenReturn(List.of());
//         when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, currentUserId)).thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.INVITED))
//             .thenReturn(Optional.empty());
//         when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(clubId, currentUserId, ClubInvitationStatus.DECLINED))
//             .thenReturn(Optional.empty());
//         when(clubAccessService.canManageClub(currentUserId, clubId)).thenReturn(true);

//         ClubDetailResponse result = clubService.updateClub(clubId, currentUserId, request);

//         verify(clubAccessService).assertCanManageClub(currentUserId, clubId);
//         assertThat(existingClub.getName()).isEqualTo("New Name");
//         assertThat(existingClub.getDescription()).isEqualTo("New Description");
//         assertThat(existingClub.getCity()).isEqualTo("Da Nang");
//         assertThat(existingClub.getDistrict()).isEqualTo("Hai Chau");
//         assertThat(existingClub.getSkillLevel()).isEqualTo("Advanced");
//         assertThat(existingClub.getScheduleText()).isEqualTo("Sat 7AM");
//         assertThat(existingClub.getContactInfo()).isEqualTo("contact@club.vn");
//         assertThat(existingClub.getClubRules()).isEqualTo("Bring your own racket");
//         assertThat(existingClub.getImageUrl()).isEqualTo("https://new.example.com/club.png");

//         assertThat(result.getName()).isEqualTo("New Name");
//         assertThat(result.getDistrict()).isEqualTo("Hai Chau");
//         assertThat(result.getSkillLevel()).isEqualTo("Advanced");
//     }

//     @Test
//     @DisplayName("getFilterOptions should return skill levels and districts")
//     void getFilterOptions_ShouldReturnRepositoryValues() {
//         when(clubRepository.findSkillLevelOptions()).thenReturn(List.of("Beginner", "Advanced"));
//         when(clubRepository.findDistrictOptions()).thenReturn(List.of("District 1", "District 3"));

//         ClubFilterOptionsResponse response = clubService.getFilterOptions();

//         assertThat(response.getSkillLevels()).containsExactly("Beginner", "Advanced");
//         assertThat(response.getDistricts()).containsExactly("District 1", "District 3");
//     }

//     @Test
//     @DisplayName("searchExploreClubs should map projection fields including district and skill level")
//     void searchExploreClubs_ShouldMapProjectionFields() {
//         ClubSummaryProjection projection = projectionSummary(
//             UUID.randomUUID(),
//             "Morning Smash",
//             "Morning players",
//             "Ho Chi Minh",
//             "District 7",
//             "Intermediate",
//             "Mon/Wed/Fri",
//             "0909000999",
//             "https://img.example.com/1.png",
//             8L
//         );

//         Page<ClubSummaryProjection> page = new PageImpl<>(List.of(projection), PageRequest.of(0, 12), 1);

//         when(clubRepository.searchExploreClubs(
//             eq("morning"),
//             eq("Intermediate"),
//             eq("District 7"),
//             any(PageRequest.class)
//         )).thenReturn(page);

//         PagedResponse<ClubSummaryResponse> response = clubService.searchExploreClubs(
//             "morning",
//             "Intermediate",
//             "District 7",
//             PageRequest.of(0, 12)
//         );

//         assertThat(response.getData()).hasSize(1);
//         ClubSummaryResponse item = response.getData().get(0);
//         assertThat(item.getName()).isEqualTo("Morning Smash");
//         assertThat(item.getDistrict()).isEqualTo("District 7");
//         assertThat(item.getSkillLevel()).isEqualTo("Intermediate");
//         assertThat(item.getScheduleText()).isEqualTo("Mon/Wed/Fri");
//         assertThat(item.getContactInfo()).isEqualTo("0909000999");
//         assertThat(item.getImageUrl()).isEqualTo("https://img.example.com/1.png");
//         assertThat(item.getMemberCount()).isEqualTo(8L);
//         assertThat(response.getMeta().getTotalElements()).isEqualTo(1);
//     }

//     private ClubUpsertRequest validUpsertRequest() {
//         ClubUpsertRequest request = new ClubUpsertRequest();
//         request.setName("Club Name");
//         request.setDescription("Club Description");
//         request.setCity("Ho Chi Minh");
//         request.setDistrict("District 1");
//         request.setSkillLevel("Intermediate");
//         request.setScheduleText("Tue 19:00");
//         request.setContactInfo("0123456789");
//         request.setClubRules("Respect all members");
//         request.setImageUrl("https://img.example.com/c.png");
//         return request;
//     }

//     private ClubMemberViewProjection projectionMember(
//         UUID userId,
//         String fullName,
//         String email,
//         String role,
//         Instant joinedAt
//     ) {
//         return new ClubMemberViewProjection() {
//             @Override
//             public UUID getUserId() {
//                 return userId;
//             }

//             @Override
//             public String getFullName() {
//                 return fullName;
//             }

//             @Override
//             public String getEmail() {
//                 return email;
//             }

//             @Override
//             public String getRole() {
//                 return role;
//             }

//             @Override
//             public Instant getJoinedAt() {
//                 return joinedAt;
//             }
//         };
//     }

//     private ClubSummaryProjection projectionSummary(
//         UUID id,
//         String name,
//         String description,
//         String city,
//         String district,
//         String skillLevel,
//         String scheduleText,
//         String contactInfo,
//         String imageUrl,
//         Long memberCount
//     ) {
//         return new ClubSummaryProjection() {
//             @Override
//             public UUID getId() {
//                 return id;
//             }

//             @Override
//             public String getName() {
//                 return name;
//             }

//             @Override
//             public String getDescription() {
//                 return description;
//             }

//             @Override
//             public String getCity() {
//                 return city;
//             }

//             @Override
//             public String getDistrict() {
//                 return district;
//             }

//             @Override
//             public String getSkillLevel() {
//                 return skillLevel;
//             }

//             @Override
//             public String getScheduleText() {
//                 return scheduleText;
//             }

//             @Override
//             public String getContactInfo() {
//                 return contactInfo;
//             }

//             @Override
//             public String getImageUrl() {
//                 return imageUrl;
//             }

//             @Override
//             public Long getMemberCount() {
//                 return memberCount;
//             }
//         };
//     }
// }
