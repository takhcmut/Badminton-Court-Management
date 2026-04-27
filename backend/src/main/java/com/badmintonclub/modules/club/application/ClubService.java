package com.badmintonclub.modules.club.application;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.club.ClubInviteMemberRequest;
import com.badmintonclub.common.request.club.ClubJoinRequestCreateRequest;
import com.badmintonclub.common.request.club.ClubMemberRoleUpdateRequest;
import com.badmintonclub.common.request.club.ClubUpsertRequest;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.common.response.club.ClubDetailResponse;
import com.badmintonclub.common.response.club.ClubFilterOptionsResponse;
import com.badmintonclub.common.response.club.ClubInvitationResponse;
import com.badmintonclub.common.response.club.ClubJoinRequestResponse;
import com.badmintonclub.common.response.club.ClubManagementResponse;
import com.badmintonclub.common.response.club.ClubMemberResponse;
import com.badmintonclub.common.response.club.ClubSummaryResponse;
import com.badmintonclub.common.response.club.ClubViewerPermissionsResponse;
import com.badmintonclub.common.response.club.MyClubsResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.club.domain.event.ClubJoinRequestApprovedEvent;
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
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubInvitationViewProjection;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubJoinRequestViewProjection;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubMemberViewProjection;
import com.badmintonclub.modules.club.infrastructure.persistence.projection.ClubSummaryProjection;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClubService {

    private static final List<String> ALLOWED_SKILL_LEVELS = List.of(
        "All Levels",
        "Beginner",
        "Beginner-Intermediate",
        "Intermediate",
        "Advanced"
    );

    private static final DateTimeFormatter REQUEST_DATE_FORMAT =
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ENGLISH);

    private final ClubRepository clubRepository;
    private final ClubMemberRepository clubMemberRepository;
    private final ClubInvitationRepository clubInvitationRepository;
    private final ClubJoinRequestRepository clubJoinRequestRepository;
    private final ClubAccessService clubAccessService;
    private final ClubRoleSyncService clubRoleSyncService;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;
    private final NotificationSender notificationSender;

    @Transactional(readOnly = true)
    public PagedResponse<ClubSummaryResponse> searchExploreClubs(
        String keyword,
        String skillLevel,
        String district,
        UUID viewerUserId,
        Pageable pageable
    ) {
        clubAccessService.assertNotStaff(viewerUserId);

        Page<ClubSummaryProjection> page = clubRepository.searchExploreClubs(
            trimToNull(keyword),
            trimToNull(skillLevel),
            trimToNull(district),
            pageable
        );

        return PagedResponse.from(page.map(this::toSummaryResponse));
    }

    @Transactional(readOnly = true)
    public ClubFilterOptionsResponse getFilterOptions(UUID viewerUserId) {
        clubAccessService.assertNotStaff(viewerUserId);

        return ClubFilterOptionsResponse.builder()
            .skillLevels(clubRepository.findSkillLevelOptions())
            .districts(clubRepository.findDistrictOptions())
            .build();
    }

    @Transactional(readOnly = true)
    public ClubDetailResponse getClubDetail(UUID clubId, UUID viewerUserId) {
        clubAccessService.assertNotStaff(viewerUserId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);
        return buildClubDetail(club, viewerUserId);
    }

    @Transactional(readOnly = true)
    public MyClubsResponse getMyClubs(UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);

        List<ClubSummaryResponse> managedClubs = clubRepository.findManagedClubSummaries(currentUserId)
            .stream()
            .map(summary -> {
                ClubSummaryResponse response = toSummaryResponse(summary);
                response.setCanManage(true);
                response.setCanEdit(clubAccessService.canAdminClub(currentUserId, summary.getId()));
                return response;
            })
            .toList();

        List<ClubSummaryResponse> joinedClubs = clubRepository.findJoinedClubSummaries(currentUserId)
            .stream()
            .map(this::toSummaryResponse)
            .toList();

        List<ClubInvitationResponse> pendingInvitations =
            clubInvitationRepository.findInvitationViewsByInvitedUserIdAndStatus(
                currentUserId,
                ClubInvitationStatus.INVITED
            )
                .stream()
                .map(this::toInvitationResponse)
                .toList();

        return MyClubsResponse.builder()
            .managedClubs(managedClubs)
            .joinedClubs(joinedClubs)
            .pendingInvitations(pendingInvitations)
            .build();
    }

    @Transactional(readOnly = true)
    public ClubManagementResponse getClubManagement(UUID clubId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanManageClub(currentUserId, clubId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);

        List<ClubJoinRequestResponse> joinRequests = clubJoinRequestRepository
            .findRequestViewsByClubIdAndStatus(clubId, ClubJoinRequestStatus.PENDING)
            .stream()
            .map(this::toJoinRequestResponse)
            .toList();

        List<UUID> pendingInvitationUserIds = clubInvitationRepository.findInvitedUserIdsByClubIdAndStatus(
            clubId,
            ClubInvitationStatus.INVITED
        );

        return ClubManagementResponse.builder()
            .club(buildClubDetail(club, currentUserId))
            .pendingJoinRequestCount(joinRequests.size())
            .joinRequests(joinRequests)
            .pendingInvitationUserIds(pendingInvitationUserIds)
            .build();
    }

    @Transactional
    public ClubDetailResponse createClub(UUID currentUserId, ClubUpsertRequest request) {
        clubAccessService.assertCanCreateClub(currentUserId);

        String skillLevel = canonicalSkillLevel(request.getSkillLevel());
        if (skillLevel == null) {
            throw new BadRequestException("400", "Invalid skill level");
        }

        ClubJoinApprovalMode joinApprovalMode = resolveJoinApprovalMode(request.getJoinApprovalMode(), true);

        ClubEntity club = ClubEntity.builder()
            .name(trimToNull(request.getName()))
            .description(trimToNull(request.getDescription()))
            .leaderUserId(currentUserId)
            .city(trimToNull(request.getCity()))
            .district(trimToNull(request.getDistrict()))
            .skillLevel(skillLevel)
            .joinApprovalMode(joinApprovalMode)
            .scheduleText(trimToNull(request.getScheduleText()))
            .contactInfo(trimToNull(request.getContactInfo()))
            .clubRules(trimToNull(request.getClubRules()))
            .imageUrl(trimToNull(request.getImageUrl()))
            .isActive(true)
            .build();

        ClubEntity saved = clubRepository.save(club);
        ensureAdminMembership(saved.getId(), currentUserId);
        clubRoleSyncService.syncClubRoles(currentUserId);

        return buildClubDetail(saved, currentUserId);
    }

    @Transactional
    public ClubDetailResponse updateClub(UUID clubId, UUID currentUserId, ClubUpsertRequest request) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanAdminClub(currentUserId, clubId);

        String skillLevel = canonicalSkillLevel(request.getSkillLevel());
        if (skillLevel == null) {
            throw new BadRequestException("400", "Invalid skill level");
        }

        ClubEntity club = clubRepository.findByIdForUpdate(clubId)
            .orElseThrow(() -> new NotFoundException("404", "Club not found with id: " + clubId));

        if (club.getDeletedAt() != null || !Boolean.TRUE.equals(club.getIsActive())) {
            throw new NotFoundException("404", "Club not found with id: " + clubId);
        }

        ClubJoinApprovalMode previousJoinApprovalMode = club.getJoinApprovalMode();
        ClubJoinApprovalMode nextJoinApprovalMode = resolveJoinApprovalMode(request.getJoinApprovalMode(), false);

        club.setName(trimToNull(request.getName()));
        club.setDescription(trimToNull(request.getDescription()));
        club.setCity(trimToNull(request.getCity()));
        club.setDistrict(trimToNull(request.getDistrict()));
        club.setSkillLevel(skillLevel);
        if (nextJoinApprovalMode != null) {
            club.setJoinApprovalMode(nextJoinApprovalMode);
        }
        club.setScheduleText(trimToNull(request.getScheduleText()));
        club.setContactInfo(trimToNull(request.getContactInfo()));
        club.setClubRules(trimToNull(request.getClubRules()));
        club.setImageUrl(trimToNull(request.getImageUrl()));

        ClubEntity savedClub = clubRepository.save(club);

        if (savedClub.getJoinApprovalMode() != ClubJoinApprovalMode.MANUAL
            && previousJoinApprovalMode != savedClub.getJoinApprovalMode()) {
            autoApproveEligiblePendingJoinRequests(savedClub, currentUserId);
        }

        return buildClubDetail(savedClub, currentUserId);
    }

    @Transactional
    public void deleteClub(UUID clubId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanAdminClub(currentUserId, clubId);

        ClubEntity club = clubRepository.findByIdForUpdate(clubId)
            .orElseThrow(() -> new NotFoundException("404", "Club not found with id: " + clubId));

        if (club.getDeletedAt() != null) {
            return;
        }

        List<UUID> affectedUserIds = clubMemberRepository.findActiveMemberViews(clubId)
            .stream()
            .map(ClubMemberViewProjection::getUserId)
            .filter(Objects::nonNull)
            .toList();

        club.setIsActive(false);
        club.setDeletedAt(OffsetDateTime.now());
        clubRepository.save(club);

        Set<UUID> usersToSync = new LinkedHashSet<>(affectedUserIds);
        usersToSync.add(club.getLeaderUserId());
        for (UUID userId : usersToSync) {
            if (userId != null) {
                clubRoleSyncService.syncClubRoles(userId);
            }
        }
    }

    @Transactional
    public ClubJoinRequestResponse requestToJoin(
        UUID clubId,
        UUID currentUserId,
        ClubJoinRequestCreateRequest request
    ) {
        clubAccessService.assertCanRequestToJoinClub(currentUserId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);
        ClubViewerPermissionsResponse permissions = buildPermissions(club, currentUserId);

        if (permissions.isCanManage() || permissions.isMember()) {
            throw new ConflictException("409", "You are already a member of this club");
        }
        if (permissions.isPendingJoinRequest()) {
            throw new ConflictException("409", "You already have a pending join request for this club");
        }
        if (permissions.isPendingInvitation()) {
            throw new ConflictException("409", "You already have a pending invitation for this club");
        }
        if (permissions.isDeclinedInvitation()) {
            throw new ConflictException("409", "You cannot join this club after declining its invitation");
        }

        ClubJoinRequestEntity entity = clubJoinRequestRepository.findByClubIdAndUserId(clubId, currentUserId)
            .orElseGet(() -> ClubJoinRequestEntity.builder()
                .clubId(clubId)
                .userId(currentUserId)
                .build());

        entity.setMessage(trimToNull(request != null ? request.getMessage() : null));
        entity.setReviewedBy(null);
        entity.setReviewedAt(null);

        ClubJoinApprovalMode approvalMode = club.getJoinApprovalMode() == null
            ? ClubJoinApprovalMode.MANUAL
            : club.getJoinApprovalMode();

        if (approvalMode == ClubJoinApprovalMode.AUTO_APPROVE_ALL
            || shouldAutoApproveBySkill(club, currentUserId, approvalMode)) {
            OffsetDateTime now = OffsetDateTime.now();
            upsertActiveMember(clubId, currentUserId, ClubMemberRole.MEMBER);
            entity.setStatus(ClubJoinRequestStatus.APPROVED);
            entity.setReviewedBy(club.getLeaderUserId());
            entity.setReviewedAt(now);

            ClubJoinRequestEntity saved = clubJoinRequestRepository.save(entity);
            clubRoleSyncService.syncClubRoles(currentUserId);
            domainEventBus.publish(new ClubJoinRequestApprovedEvent(
                saved.getId(),
                club.getId(),
                club.getName(),
                saved.getUserId(),
                club.getLeaderUserId(),
                now
            ));
            return toJoinRequestResponse(saved);
        }

        entity.setStatus(ClubJoinRequestStatus.PENDING);
        ClubJoinRequestEntity savedRequest = clubJoinRequestRepository.save(entity);
        sendClubJoinRequestNotification(savedRequest, club);
        return toJoinRequestResponse(savedRequest);
    }

    @Transactional
    public ClubJoinRequestResponse approveJoinRequest(UUID clubId, UUID requestId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanManageClub(currentUserId, clubId);
        ClubJoinRequestEntity joinRequest = getPendingJoinRequest(clubId, requestId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);

        upsertActiveMember(clubId, joinRequest.getUserId(), ClubMemberRole.MEMBER);
        joinRequest.setStatus(ClubJoinRequestStatus.APPROVED);
        joinRequest.setReviewedBy(currentUserId);
        joinRequest.setReviewedAt(OffsetDateTime.now());

        ClubJoinRequestEntity saved = clubJoinRequestRepository.save(joinRequest);
        clubRoleSyncService.syncClubRoles(joinRequest.getUserId());
        sendJoinRequestReviewedNotification(saved, club, true);
        domainEventBus.publish(new ClubJoinRequestApprovedEvent(
            saved.getId(),
            club.getId(),
            club.getName(),
            saved.getUserId(),
            currentUserId,
            OffsetDateTime.now()
        ));
        return toJoinRequestResponse(saved);
    }

    @Transactional
    public ClubJoinRequestResponse rejectJoinRequest(UUID clubId, UUID requestId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanManageClub(currentUserId, clubId);
        ClubJoinRequestEntity joinRequest = getPendingJoinRequest(clubId, requestId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);

        joinRequest.setStatus(ClubJoinRequestStatus.REJECTED);
        joinRequest.setReviewedBy(currentUserId);
        joinRequest.setReviewedAt(OffsetDateTime.now());

        ClubJoinRequestEntity saved = clubJoinRequestRepository.save(joinRequest);
        sendJoinRequestReviewedNotification(saved, club, false);
        return toJoinRequestResponse(saved);
    }

    @Transactional
    public ClubInvitationResponse inviteMember(UUID clubId, UUID currentUserId, ClubInviteMemberRequest request) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanManageClub(currentUserId, clubId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);

        UUID targetUserId = request.getUserId();
        userRepository.findById(targetUserId)
            .orElseThrow(() -> new NotFoundException("404", "User not found with id: " + targetUserId));
        clubAccessService.assertNotStaff(targetUserId);

        if (clubMemberRepository.existsByClubIdAndUserIdAndIsActiveTrue(clubId, targetUserId)) {
            throw new ConflictException("409", "User is already a member of this club");
        }

        ClubJoinRequestEntity existingJoinRequest = clubJoinRequestRepository.findByClubIdAndUserId(clubId, targetUserId)
            .orElse(null);
        if (existingJoinRequest != null && existingJoinRequest.getStatus() == ClubJoinRequestStatus.PENDING) {
            throw new ConflictException("409", "User already has a pending join request for this club");
        }

        ClubInvitationEntity invitation = clubInvitationRepository.findByClubIdAndInvitedUserId(clubId, targetUserId)
            .orElse(null);

        if (invitation != null && invitation.getStatus() == ClubInvitationStatus.INVITED) {
            throw new ConflictException("409", "User already has a pending invitation for this club");
        }

        if (invitation == null) {
            invitation = ClubInvitationEntity.builder()
                .clubId(clubId)
                .invitedUserId(targetUserId)
                .build();
        }

        invitation.setInvitedByUserId(currentUserId);
        invitation.setStatus(ClubInvitationStatus.INVITED);
        invitation.setRespondedAt(null);

        ClubInvitationEntity savedInvitation = clubInvitationRepository.save(invitation);
        sendClubInvitationNotification(savedInvitation, club);
        return toInvitationResponse(savedInvitation, club);
    }

    @Transactional
    public ClubInvitationResponse acceptInvitation(UUID invitationId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        ClubInvitationEntity invitation = getPendingInvitation(invitationId, currentUserId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(invitation.getClubId());

        upsertActiveMember(club.getId(), currentUserId, ClubMemberRole.MEMBER);
        invitation.setStatus(ClubInvitationStatus.ACCEPTED);
        invitation.setRespondedAt(OffsetDateTime.now());

        ClubInvitationEntity saved = clubInvitationRepository.save(invitation);
        clubRoleSyncService.syncClubRoles(currentUserId);
        return toInvitationResponse(saved, club);
    }

    @Transactional
    public ClubInvitationResponse declineInvitation(UUID invitationId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        ClubInvitationEntity invitation = getPendingInvitation(invitationId, currentUserId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(invitation.getClubId());

        invitation.setStatus(ClubInvitationStatus.DECLINED);
        invitation.setRespondedAt(OffsetDateTime.now());

        return toInvitationResponse(clubInvitationRepository.save(invitation), club);
    }

    @Transactional
    public void removeMember(UUID clubId, UUID memberUserId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanManageClub(currentUserId, clubId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);

        ClubMemberEntity existingMember = clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, memberUserId)
            .orElseThrow(() -> new NotFoundException("404", "Club member not found"));

        ClubMemberRole actorRole = clubAccessService.isAdmin(currentUserId)
            ? ClubMemberRole.ADMIN
            : clubAccessService.getClubRole(currentUserId, clubId);
        ClubMemberRole targetRole = clubAccessService.normalizeRole(existingMember.getRole(), memberUserId.equals(club.getLeaderUserId()));
        if (targetRole == ClubMemberRole.ADMIN) {
            throw new BadRequestException("400", "Club admins cannot be removed from the club");
        }
        if (!clubAccessService.canRemoveRole(actorRole, targetRole)) {
            throw new BadRequestException("400", "You cannot remove this club member");
        }

        int updated = clubMemberRepository.deactivateMember(clubId, memberUserId, ClubMemberRole.ADMIN);
        if (updated == 0) {
            throw new NotFoundException("404", "Club member not found");
        }

        clubRoleSyncService.syncClubRoles(memberUserId);
    }

    @Transactional
    public void leaveClub(UUID clubId, UUID currentUserId) {
        clubAccessService.assertNotStaff(currentUserId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);

        ClubMemberEntity existingMember = clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, currentUserId)
            .orElseThrow(() -> new NotFoundException("404", "Club member not found"));

        ClubMemberRole currentRole = clubAccessService.normalizeRole(
            existingMember.getRole(),
            currentUserId.equals(club.getLeaderUserId())
        );
        if (currentRole == ClubMemberRole.ADMIN && activeAdminCount(clubId) <= 1) {
            throw new BadRequestException("400", "Club must always have at least one admin");
        }

        existingMember.setIsActive(false);
        clubMemberRepository.save(existingMember);
        clubRoleSyncService.syncClubRoles(currentUserId);
    }

    @Transactional
    public ClubMemberResponse updateMemberRole(UUID clubId, UUID memberUserId, UUID currentUserId, ClubMemberRoleUpdateRequest request) {
        clubAccessService.assertNotStaff(currentUserId);
        clubAccessService.assertCanAdminClub(currentUserId, clubId);
        ClubEntity club = clubAccessService.getActiveClubOrThrow(clubId);
        ClubMemberEntity member = clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, memberUserId)
            .orElseThrow(() -> new NotFoundException("404", "Club member not found"));
        ClubMemberRole currentRole = clubAccessService.normalizeRole(member.getRole(), memberUserId.equals(club.getLeaderUserId()));
        ClubMemberRole nextRole = parseClubRole(request == null ? null : request.getRole());

        if (currentRole == ClubMemberRole.ADMIN && nextRole != ClubMemberRole.ADMIN && activeAdminCount(clubId) <= 1) {
            throw new BadRequestException("400", "Club must always have at least one admin");
        }

        member.setRole(nextRole);
        ClubMemberEntity saved = clubMemberRepository.save(member);
        clubRoleSyncService.syncClubRoles(memberUserId);
        return buildMemberResponse(saved, true);
    }

    private ClubInvitationEntity getPendingInvitation(UUID invitationId, UUID invitedUserId) {
        ClubInvitationEntity invitation = clubInvitationRepository.findByIdAndInvitedUserId(invitationId, invitedUserId)
            .orElseThrow(() -> new NotFoundException("404", "Invitation not found"));

        if (invitation.getStatus() != ClubInvitationStatus.INVITED) {
            throw new ConflictException("409", "This invitation has already been responded to");
        }

        if (clubMemberRepository.existsByClubIdAndUserIdAndIsActiveTrue(invitation.getClubId(), invitedUserId)) {
            throw new ConflictException("409", "You are already a member of this club");
        }

        return invitation;
    }

    private ClubJoinRequestEntity getPendingJoinRequest(UUID clubId, UUID requestId) {
        ClubJoinRequestEntity joinRequest = clubJoinRequestRepository.findByIdAndClubId(requestId, clubId)
            .orElseThrow(() -> new NotFoundException("404", "Join request not found"));

        if (joinRequest.getStatus() != ClubJoinRequestStatus.PENDING) {
            throw new ConflictException("409", "Only pending join requests can be reviewed");
        }

        return joinRequest;
    }

    private ClubMemberEntity upsertActiveMember(UUID clubId, UUID userId, ClubMemberRole role) {
        ClubMemberEntity member = clubMemberRepository.findByClubIdAndUserId(clubId, userId)
            .orElseGet(() -> ClubMemberEntity.builder()
                .clubId(clubId)
                .userId(userId)
                .build());

        member.setRole(role);
        member.setIsActive(true);
        if (member.getJoinedAt() == null) {
            member.setJoinedAt(OffsetDateTime.now());
        }

        return clubMemberRepository.save(member);
    }

    private void ensureAdminMembership(UUID clubId, UUID leaderUserId) {
        if (clubMemberRepository.existsByClubIdAndUserIdAndRoleAndIsActiveTrue(
            clubId,
            leaderUserId,
            ClubMemberRole.ADMIN
        )) {
            return;
        }

        ClubMemberEntity member = clubMemberRepository.findByClubIdAndUserId(clubId, leaderUserId)
            .orElseGet(() -> ClubMemberEntity.builder()
                .clubId(clubId)
                .userId(leaderUserId)
                .build());

        member.setRole(ClubMemberRole.ADMIN);
        member.setIsActive(true);
        if (member.getJoinedAt() == null) {
            member.setJoinedAt(OffsetDateTime.now());
        }
        clubMemberRepository.save(member);
    }

    private ClubDetailResponse buildClubDetail(ClubEntity club, UUID viewerUserId) {
        List<ClubMemberViewProjection> memberViews = clubMemberRepository.findActiveMemberViews(club.getId());
        ClubViewerPermissionsResponse permissions = buildPermissions(club, viewerUserId);

        ClubMemberRole viewerRole = viewerUserId == null
            ? null
            : clubAccessService.isAdmin(viewerUserId)
                ? ClubMemberRole.ADMIN
                : clubAccessService.getClubRole(viewerUserId, club.getId());
        List<ClubMemberResponse> members = memberViews.stream()
            .map(view -> toMemberResponse(view, club.getId(), viewerRole))
            .toList();

        return ClubDetailResponse.builder()
            .id(club.getId())
            .name(club.getName())
            .description(club.getDescription())
            .city(club.getCity())
            .district(club.getDistrict())
            .locationText(buildLocationText(club))
            .skillLevel(club.getSkillLevel())
            .joinApprovalMode(club.getJoinApprovalMode() == null ? ClubJoinApprovalMode.MANUAL.name() : club.getJoinApprovalMode().name())
            .scheduleText(club.getScheduleText())
            .contactInfo(club.getContactInfo())
            .clubRules(club.getClubRules())
            .imageUrl(trimToNull(club.getImageUrl()))
            .memberCount(memberViews.size())
            .permissions(permissions)
            .members(members)
            .build();
    }

    private ClubViewerPermissionsResponse buildPermissions(ClubEntity club, UUID viewerUserId) {
        if (viewerUserId == null) {
            return emptyPermissions();
        }

        ClubMemberEntity membership = clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(club.getId(), viewerUserId)
            .orElse(null);
        ClubJoinRequestEntity joinRequest = clubJoinRequestRepository.findByClubIdAndUserId(club.getId(), viewerUserId)
            .orElse(null);
        ClubInvitationEntity invitation = clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(
            club.getId(),
            viewerUserId,
            ClubInvitationStatus.INVITED
        ).orElse(null);
        ClubInvitationEntity declinedInvitation = clubInvitationRepository.findByClubIdAndInvitedUserIdAndStatus(
            club.getId(),
            viewerUserId,
            ClubInvitationStatus.DECLINED
        ).orElse(null);

        ClubMemberRole clubRole = clubAccessService.getClubRole(viewerUserId, club.getId());
        boolean isSystemAdmin = clubAccessService.isAdmin(viewerUserId);
        boolean isClubAdmin = clubRole == ClubMemberRole.ADMIN;
        boolean isAdmin = isSystemAdmin || isClubAdmin;
        boolean isManager = clubRole == ClubMemberRole.MANAGER;
        boolean isLeader = isClubAdmin || isManager;
        boolean isMember = membership != null || isLeader;
        boolean hasPendingJoinRequest = joinRequest != null && joinRequest.getStatus() == ClubJoinRequestStatus.PENDING;
        boolean hasPendingInvitation = invitation != null;
        boolean hasDeclinedInvitation = declinedInvitation != null;
        boolean canManage = isAdmin || isManager;
        boolean canRequestToJoin = clubAccessService.canRequestToJoinClub(viewerUserId);

        return ClubViewerPermissionsResponse.builder()
            .canManage(canManage)
            .canEdit(isAdmin)
            .canDelete(isAdmin)
            .canInviteMember(canManage)
            .canReviewJoinRequests(canManage)
            .canRemoveMembers(canManage)
            .canChangeMemberRoles(isAdmin)
            .canJoin(canRequestToJoin && !canManage && !isMember && !hasPendingJoinRequest && !hasPendingInvitation && !hasDeclinedInvitation)
            .member(isMember)
            .leader(isLeader)
            .pendingJoinRequest(hasPendingJoinRequest)
            .pendingInvitation(hasPendingInvitation)
            .declinedInvitation(hasDeclinedInvitation)
            .build();
    }

    private ClubViewerPermissionsResponse emptyPermissions() {
        return ClubViewerPermissionsResponse.builder()
            .canManage(false)
            .canEdit(false)
            .canDelete(false)
            .canInviteMember(false)
            .canReviewJoinRequests(false)
            .canRemoveMembers(false)
            .canChangeMemberRoles(false)
            .canJoin(false)
            .member(false)
            .leader(false)
            .pendingJoinRequest(false)
            .pendingInvitation(false)
            .declinedInvitation(false)
            .build();
    }

    private ClubSummaryResponse toSummaryResponse(ClubSummaryProjection summary) {
        return ClubSummaryResponse.builder()
            .id(summary.getId())
            .name(summary.getName())
            .description(summary.getDescription())
            .city(summary.getCity())
            .district(summary.getDistrict())
            .skillLevel(summary.getSkillLevel())
            .scheduleText(summary.getScheduleText())
            .contactInfo(summary.getContactInfo())
            .imageUrl(trimToNull(summary.getImageUrl()))
            .memberCount(summary.getMemberCount() == null ? 0L : summary.getMemberCount())
            .canManage(false)
            .canEdit(false)
            .build();
    }

    private ClubMemberResponse toMemberResponse(ClubMemberViewProjection view, UUID clubId, ClubMemberRole actorRole) {
        String role = trimToNull(view.getRole());
        ClubMemberRole targetRole = normalizeStoredRole(role);
        boolean removable = clubAccessService.canRemoveRole(actorRole, targetRole)
            && targetRole != ClubMemberRole.ADMIN;
        String email = trimToNull(view.getEmail());
        String fullName = trimToNull(view.getFullName());

        return ClubMemberResponse.builder()
            .userId(view.getUserId())
            .fullName(fullName != null ? fullName : email)
            .email(email)
            .role(targetRole.name())
            .roleLabel(roleLabel(targetRole))
            .initials(initialsOf(fullName, email))
            .joinedAtLabel(formatDate(view.getJoinedAt()))
            .removable(removable)
            .build();
    }

    private String formatDate(Instant value) {
        if (value == null) {
            return null;
        }

        return DateTimeFormatter.ofPattern("dd/MM/yyyy")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
            .format(value);
    }

    private ClubMemberResponse buildMemberResponse(ClubMemberEntity member, boolean canRemove) {
        var user = userRepository.findById(member.getUserId())
            .orElseThrow(() -> new NotFoundException("404", "User not found"));

        String fullName = trimToNull(user.getFullName());
        String email = trimToNull(user.getEmail());
        ClubMemberRole normalizedRole = normalizeStoredRole(member.getRole() == null ? null : member.getRole().name());

        return ClubMemberResponse.builder()
            .userId(member.getUserId())
            .fullName(fullName != null ? fullName : email)
            .email(email)
            .role(normalizedRole.name())
            .roleLabel(roleLabel(normalizedRole))
            .initials(initialsOf(fullName, email))
            .joinedAtLabel(formatDate(member.getJoinedAt()))
            .removable(canRemove && normalizedRole != ClubMemberRole.ADMIN)
            .build();
    }

    private ClubJoinRequestResponse toJoinRequestResponse(ClubJoinRequestViewProjection view) {
        String email = trimToNull(view.getEmail());
        String fullName = trimToNull(view.getFullName());

        return ClubJoinRequestResponse.builder()
            .id(view.getId())
            .userId(view.getUserId())
            .fullName(fullName != null ? fullName : email)
            .email(email)
            .message(trimToNull(view.getMessage()))
            .requestedAtLabel(formatDate(view.getCreatedAt()))
            .build();
    }

    private ClubJoinRequestResponse toJoinRequestResponse(ClubJoinRequestEntity entity) {
        var user = userRepository.findById(entity.getUserId())
            .orElseThrow(() -> new NotFoundException("404", "User not found"));

        String fullName = trimToNull(user.getFullName());
        String email = trimToNull(user.getEmail());

        return ClubJoinRequestResponse.builder()
            .id(entity.getId())
            .userId(entity.getUserId())
            .fullName(fullName != null ? fullName : email)
            .email(email)
            .message(trimToNull(entity.getMessage()))
            .requestedAtLabel(formatDate(entity.getCreatedAt()))
            .build();
    }

    private ClubInvitationResponse toInvitationResponse(ClubInvitationViewProjection view) {
        return ClubInvitationResponse.builder()
            .id(view.getId())
            .clubId(view.getClubId())
            .clubName(view.getClubName())
            .city(trimToNull(view.getCity()))
            .district(trimToNull(view.getDistrict()))
            .clubImageUrl(trimToNull(view.getClubImageUrl()))
            .invitedByName(trimToNull(view.getInvitedByName()))
            .invitedByEmail(trimToNull(view.getInvitedByEmail()))
            .invitedAtLabel(formatDate(view.getInvitedAt()))
            .status(ClubInvitationStatus.INVITED.name())
            .build();
    }

    private ClubInvitationResponse toInvitationResponse(ClubInvitationEntity entity, ClubEntity club) {
        var inviter = userRepository.findById(entity.getInvitedByUserId())
            .orElseThrow(() -> new NotFoundException("404", "User not found"));

        String invitedByName = trimToNull(inviter.getFullName());
        String invitedByEmail = trimToNull(inviter.getEmail());

        return ClubInvitationResponse.builder()
            .id(entity.getId())
            .clubId(club.getId())
            .clubName(club.getName())
            .city(trimToNull(club.getCity()))
            .district(trimToNull(club.getDistrict()))
            .clubImageUrl(trimToNull(club.getImageUrl()))
            .invitedByName(invitedByName != null ? invitedByName : invitedByEmail)
            .invitedByEmail(invitedByEmail)
            .invitedAtLabel(formatDate(entity.getUpdatedAt()))
            .status(entity.getStatus() == null ? null : entity.getStatus().name())
            .build();
    }

    private String buildLocationText(ClubEntity club) {
        List<String> parts = new ArrayList<>();
        if (trimToNull(club.getDistrict()) != null) {
            parts.add(trimToNull(club.getDistrict()));
        }
        if (trimToNull(club.getCity()) != null) {
            parts.add(trimToNull(club.getCity()));
        }
        return String.join(", ", parts);
    }

    private String formatDate(OffsetDateTime value) {
        if (value == null) {
            return "";
        }
        return value.format(REQUEST_DATE_FORMAT);
    }

    private String initialsOf(String fullName, String email) {
        String source = trimToNull(fullName);
        if (source == null) {
            source = trimToNull(email);
        }
        if (source == null) {
            return "?";
        }

        String[] parts = source.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ENGLISH);
        }

        String first = parts[0].substring(0, 1);
        String last = parts[parts.length - 1].substring(0, 1);
        return (first + last).toUpperCase(Locale.ENGLISH);
    }

    private void sendClubInvitationNotification(ClubInvitationEntity invitation, ClubEntity club) {
        if (invitation == null || invitation.getInvitedUserId() == null || club == null) {
            return;
        }

        notificationSender.send(NotificationMessage.builder()
            .channel("IN_APP")
            .recipient(invitation.getInvitedUserId().toString())
            .type("club")
            .subject("New club invitation")
            .content("You have been invited to join " + club.getName() + ".")
            .actionUrl("/my-clubs")
            .sourceEventType("CLUB_INVITATION_CREATED")
            .sourceAggregateId(invitation.getId())
            .build());
    }

    private void sendClubJoinRequestNotification(ClubJoinRequestEntity joinRequest, ClubEntity club) {
        if (joinRequest == null || club == null || club.getLeaderUserId() == null) {
            return;
        }

        UserEntity requester = userRepository.findById(joinRequest.getUserId()).orElse(null);
        String requesterName = requester == null
            ? "A player"
            : Objects.requireNonNullElse(trimToNull(requester.getFullName()), trimToNull(requester.getEmail()));

        notificationSender.send(NotificationMessage.builder()
            .channel("IN_APP")
            .recipient(club.getLeaderUserId().toString())
            .type("club")
            .subject("New club join request")
            .content((requesterName == null ? "A player" : requesterName) + " requested to join " + club.getName() + ".")
            .actionUrl("/clubs/" + club.getId() + "/manage")
            .sourceEventType("CLUB_JOIN_REQUEST_CREATED")
            .sourceAggregateId(joinRequest.getId())
            .build());
    }

    private void sendJoinRequestReviewedNotification(ClubJoinRequestEntity joinRequest, ClubEntity club, boolean approved) {
        if (joinRequest == null || club == null || joinRequest.getUserId() == null) {
            return;
        }

        notificationSender.send(NotificationMessage.builder()
            .channel("IN_APP")
            .recipient(joinRequest.getUserId().toString())
            .type("club")
            .subject(approved ? "Club join request approved" : "Club join request rejected")
            .content("Your request to join " + club.getName() + " was " + (approved ? "approved." : "rejected."))
            .actionUrl(approved ? "/my-clubs" : "/clubs/" + club.getId())
            .sourceEventType(approved ? "CLUB_JOIN_REQUEST_APPROVED" : "CLUB_JOIN_REQUEST_REJECTED")
            .sourceAggregateId(joinRequest.getId())
            .build());
    }

    private String canonicalSkillLevel(String raw) {
        String trimmed = trimToNull(raw);
        if (trimmed == null) {
            return null;
        }

        return ALLOWED_SKILL_LEVELS.stream()
            .filter(option -> option.equalsIgnoreCase(trimmed))
            .findFirst()
            .orElse(null);
    }

    private ClubJoinApprovalMode resolveJoinApprovalMode(String raw, boolean useDefaultWhenBlank) {
        String trimmed = trimToNull(raw);
        if (trimmed == null) {
            return useDefaultWhenBlank ? ClubJoinApprovalMode.MANUAL : null;
        }

        try {
            return ClubJoinApprovalMode.valueOf(trimmed.toUpperCase(Locale.ENGLISH));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("400", "Invalid join approval mode");
        }
    }

    private void autoApproveEligiblePendingJoinRequests(ClubEntity club, UUID reviewerUserId) {
        OffsetDateTime now = OffsetDateTime.now();
        List<ClubJoinRequestEntity> pendingRequests =
            clubJoinRequestRepository.findByClubIdAndStatus(club.getId(), ClubJoinRequestStatus.PENDING);

        for (ClubJoinRequestEntity pendingRequest : pendingRequests) {
            if (!shouldAutoApproveRequest(club, pendingRequest.getUserId())) {
                continue;
            }

            upsertActiveMember(club.getId(), pendingRequest.getUserId(), ClubMemberRole.MEMBER);
            pendingRequest.setStatus(ClubJoinRequestStatus.APPROVED);
            pendingRequest.setReviewedBy(reviewerUserId);
            pendingRequest.setReviewedAt(now);

            ClubJoinRequestEntity saved = clubJoinRequestRepository.save(pendingRequest);
            clubRoleSyncService.syncClubRoles(saved.getUserId());
            domainEventBus.publish(new ClubJoinRequestApprovedEvent(
                saved.getId(),
                club.getId(),
                club.getName(),
                saved.getUserId(),
                reviewerUserId,
                now
            ));
        }
    }

    private boolean shouldAutoApproveRequest(ClubEntity club, UUID userId) {
        ClubJoinApprovalMode approvalMode = club.getJoinApprovalMode() == null
            ? ClubJoinApprovalMode.MANUAL
            : club.getJoinApprovalMode();

        if (approvalMode == ClubJoinApprovalMode.AUTO_APPROVE_ALL) {
            return true;
        }

        return shouldAutoApproveBySkill(club, userId, approvalMode);
    }

    private boolean shouldAutoApproveBySkill(ClubEntity club, UUID userId, ClubJoinApprovalMode approvalMode) {
        if (approvalMode != ClubJoinApprovalMode.AUTO_APPROVE_BY_SKILL || userId == null) {
            return false;
        }

        String minimumSkillLevel = canonicalSkillLevel(club.getSkillLevel());
        if (minimumSkillLevel == null || "All Levels".equalsIgnoreCase(minimumSkillLevel)) {
            return true;
        }

        UserEntity user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("404", "User not found"));

        String userSkillLevel = canonicalSkillLevel(user.getSkillLevel());
        if (userSkillLevel == null) {
            return false;
        }

        return skillLevelRank(userSkillLevel) >= skillLevelRank(minimumSkillLevel);
    }

    private int skillLevelRank(String skillLevel) {
        String normalized = canonicalSkillLevel(skillLevel);
        if (normalized == null) {
            return -1;
        }

        return switch (normalized) {
            case "All Levels" -> 0;
            case "Beginner" -> 1;
            case "Beginner-Intermediate" -> 2;
            case "Intermediate" -> 3;
            case "Advanced" -> 4;
            default -> -1;
        };
    }

    private ClubMemberRole parseClubRole(String raw) {
        String normalized = trimToNull(raw);
        if (normalized == null) {
            throw new BadRequestException("400", "Club role is required");
        }

        return switch (normalized.toUpperCase(Locale.ENGLISH)) {
            case "ADMIN" -> ClubMemberRole.ADMIN;
            case "MANAGER", "LEADER" -> ClubMemberRole.MANAGER;
            case "MEMBER" -> ClubMemberRole.MEMBER;
            default -> throw new BadRequestException("400", "Invalid club role");
        };
    }

    private ClubMemberRole normalizeStoredRole(String raw) {
        if ("ADMIN".equalsIgnoreCase(raw)) {
            return ClubMemberRole.ADMIN;
        }
        if ("MANAGER".equalsIgnoreCase(raw) || "LEADER".equalsIgnoreCase(raw)) {
            return ClubMemberRole.MANAGER;
        }
        return ClubMemberRole.MEMBER;
    }

    private String roleLabel(ClubMemberRole role) {
        return switch (role) {
            case ADMIN -> "Admin";
            case MANAGER, LEADER -> "Manager";
            case MEMBER -> "Member";
        };
    }

    private long activeAdminCount(UUID clubId) {
        return clubMemberRepository.countByClubIdAndRoleAndIsActiveTrue(clubId, ClubMemberRole.ADMIN)
            + clubMemberRepository.countByClubIdAndRoleAndIsActiveTrue(clubId, ClubMemberRole.LEADER);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
