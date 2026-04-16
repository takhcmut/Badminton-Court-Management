package com.badmintonclub.modules.club.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.request.club.ClubInviteMemberRequest;
import com.badmintonclub.common.request.club.ClubJoinRequestCreateRequest;
import com.badmintonclub.common.response.club.ClubInvitationResponse;
import com.badmintonclub.common.response.club.ClubJoinRequestResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.club.domain.model.ClubInvitationStatus;
import com.badmintonclub.modules.club.domain.model.ClubJoinApprovalMode;
import com.badmintonclub.modules.club.domain.model.ClubJoinRequestStatus;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubInvitationEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubJoinRequestEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubInvitationRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubJoinRequestRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubMemberRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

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
    @DisplayName("inviteMember should persist a club invitation and notify the target user")
    void inviteMember_WithEligibleUser_SavesInvitationAndSendsNotification() {
        UUID clubId = UUID.randomUUID();
        UUID inviterId = UUID.randomUUID();
        UUID invitedUserId = UUID.randomUUID();

        ClubEntity club = ClubEntity.builder()
            .id(clubId)
            .name("Morning Smash")
            .leaderUserId(inviterId)
            .build();

        UserEntity invitedUser = UserEntity.builder()
            .id(invitedUserId)
            .email("invitee@example.com")
            .build();

        UserEntity inviter = UserEntity.builder()
            .id(inviterId)
            .fullName("Club Leader")
            .email("leader@example.com")
            .build();

        ClubInvitationEntity savedInvitation = ClubInvitationEntity.builder()
            .id(UUID.randomUUID())
            .clubId(clubId)
            .invitedUserId(invitedUserId)
            .invitedByUserId(inviterId)
            .status(ClubInvitationStatus.INVITED)
            .updatedAt(OffsetDateTime.now())
            .build();

        ClubInviteMemberRequest request = new ClubInviteMemberRequest();
        request.setUserId(invitedUserId);

        when(clubAccessService.getActiveClubOrThrow(clubId)).thenReturn(club);
        when(userRepository.findById(invitedUserId)).thenReturn(Optional.of(invitedUser));
        when(userRepository.findById(inviterId)).thenReturn(Optional.of(inviter));
        when(clubMemberRepository.existsByClubIdAndUserIdAndIsActiveTrue(clubId, invitedUserId)).thenReturn(false);
        when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, invitedUserId)).thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserId(clubId, invitedUserId)).thenReturn(Optional.empty());
        when(clubInvitationRepository.save(any(ClubInvitationEntity.class))).thenReturn(savedInvitation);

        ClubInvitationResponse response = clubService.inviteMember(clubId, inviterId, request);

        assertThat(response.getClubId()).isEqualTo(clubId);
        assertThat(response.getClubName()).isEqualTo("Morning Smash");
        assertThat(response.getStatus()).isEqualTo(ClubInvitationStatus.INVITED.name());

        ArgumentCaptor<NotificationMessage> notificationCaptor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(notificationSender).send(notificationCaptor.capture());

        NotificationMessage notification = notificationCaptor.getValue();
        assertThat(notification.getRecipient()).isEqualTo(invitedUserId.toString());
        assertThat(notification.getType()).isEqualTo("club");
        assertThat(notification.getActionUrl()).isEqualTo("/my-clubs");
    }

    @Test
    @DisplayName("requestToJoin should notify the club leader when a manual request is created")
    void requestToJoin_WithManualApproval_SendsLeaderNotification() {
        UUID clubId = UUID.randomUUID();
        UUID leaderUserId = UUID.randomUUID();
        UUID requesterUserId = UUID.randomUUID();

        ClubEntity club = ClubEntity.builder()
            .id(clubId)
            .name("Weekend Birds")
            .leaderUserId(leaderUserId)
            .joinApprovalMode(ClubJoinApprovalMode.MANUAL)
            .skillLevel("All Levels")
            .build();

        UserEntity requester = UserEntity.builder()
            .id(requesterUserId)
            .fullName("Player One")
            .email("player@example.com")
            .build();

        ClubJoinRequestEntity savedRequest = ClubJoinRequestEntity.builder()
            .id(UUID.randomUUID())
            .clubId(clubId)
            .userId(requesterUserId)
            .status(ClubJoinRequestStatus.PENDING)
            .createdAt(OffsetDateTime.now())
            .build();

        ClubJoinRequestCreateRequest request = new ClubJoinRequestCreateRequest();
        request.setMessage("I'd love to join the weekly rotation.");

        when(clubAccessService.getActiveClubOrThrow(clubId)).thenReturn(club);
        when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, requesterUserId))
            .thenReturn(Optional.empty());
        when(clubJoinRequestRepository.findByClubIdAndUserId(clubId, requesterUserId))
            .thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(
            clubId,
            requesterUserId,
            ClubInvitationStatus.INVITED
        )).thenReturn(Optional.empty());
        when(clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(
            clubId,
            requesterUserId,
            ClubInvitationStatus.DECLINED
        )).thenReturn(Optional.empty());
        when(clubJoinRequestRepository.save(any(ClubJoinRequestEntity.class))).thenReturn(savedRequest);
        when(userRepository.findById(requesterUserId)).thenReturn(Optional.of(requester));
        when(userRepository.findById(savedRequest.getUserId())).thenReturn(Optional.of(requester));

        ClubJoinRequestResponse response = clubService.requestToJoin(clubId, requesterUserId, request);

        assertThat(response.getId()).isEqualTo(savedRequest.getId());
        assertThat(response.getUserId()).isEqualTo(requesterUserId);

        ArgumentCaptor<NotificationMessage> notificationCaptor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(notificationSender).send(notificationCaptor.capture());

        NotificationMessage notification = notificationCaptor.getValue();
        assertThat(notification.getRecipient()).isEqualTo(leaderUserId.toString());
        assertThat(notification.getType()).isEqualTo("club");
        assertThat(notification.getActionUrl()).isEqualTo("/clubs/" + clubId + "/manage");
    }
}
