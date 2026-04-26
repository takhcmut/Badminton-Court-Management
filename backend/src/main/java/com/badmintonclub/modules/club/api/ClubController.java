package com.badmintonclub.modules.club.api;

import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.club.ClubInviteMemberRequest;
import com.badmintonclub.common.request.club.ClubJoinRequestCreateRequest;
import com.badmintonclub.common.request.club.ClubMemberRoleUpdateRequest;
import com.badmintonclub.common.request.club.ClubSearchRequest;
import com.badmintonclub.common.request.club.ClubUpsertRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.PagedResponse;
import com.badmintonclub.common.response.club.ClubDetailResponse;
import com.badmintonclub.common.response.club.ClubFilterOptionsResponse;
import com.badmintonclub.common.response.club.ClubInvitationResponse;
import com.badmintonclub.common.response.club.ClubJoinRequestResponse;
import com.badmintonclub.common.response.club.ClubManagementResponse;
import com.badmintonclub.common.response.club.ClubMemberResponse;
import com.badmintonclub.common.response.club.ClubSummaryResponse;
import com.badmintonclub.common.response.club.MyClubsResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.club.application.ClubService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/clubs")
@RequiredArgsConstructor
public class ClubController {

    private final ClubService clubService;
    private final CurrentUserFacade currentUserFacade;

    @GetMapping
    public ApiResponse<PagedResponse<ClubSummaryResponse>> getExploreClubs(
        @Valid @ModelAttribute ClubSearchRequest request
    ) {
        return ApiResponse.<PagedResponse<ClubSummaryResponse>>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.searchExploreClubs(
                request.getKeyword(),
                request.getSkillLevel(),
                request.getDistrict(),
                currentUserFacade.getCurrentUserIdOrNull(),
                PageRequest.of(request.getPage(), request.getSize())
            ))
            .build();
    }

    @GetMapping("/filter-options")
    public ApiResponse<ClubFilterOptionsResponse> getFilterOptions() {
        return ApiResponse.<ClubFilterOptionsResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.getFilterOptions(currentUserFacade.getCurrentUserIdOrNull()))
            .build();
    }

    @GetMapping("/my")
    public ApiResponse<MyClubsResponse> getMyClubs() {
        return ApiResponse.<MyClubsResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.getMyClubs(currentUserFacade.getCurrentUserId()))
            .build();
    }

    @GetMapping("/{clubId}")
    public ApiResponse<ClubDetailResponse> getClubDetail(@PathVariable UUID clubId) {
        return ApiResponse.<ClubDetailResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.getClubDetail(clubId, currentUserFacade.getCurrentUserIdOrNull()))
            .build();
    }

    @GetMapping("/{clubId}/management")
    public ApiResponse<ClubManagementResponse> getClubManagement(@PathVariable UUID clubId) {
        return ApiResponse.<ClubManagementResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.getClubManagement(clubId, currentUserFacade.getCurrentUserId()))
            .build();
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ClubDetailResponse>> createClub(
        @Valid @RequestBody ClubUpsertRequest request
    ) {
        ClubDetailResponse details = clubService.createClub(currentUserFacade.getCurrentUserId(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.<ClubDetailResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(details)
                .build()
        );
    }

    @PutMapping("/{clubId}")
    public ApiResponse<ClubDetailResponse> updateClub(
        @PathVariable UUID clubId,
        @Valid @RequestBody ClubUpsertRequest request
    ) {
        return ApiResponse.<ClubDetailResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.updateClub(clubId, currentUserFacade.getCurrentUserId(), request))
            .build();
    }

    @DeleteMapping("/{clubId}")
    public ApiResponse<String> deleteClub(@PathVariable UUID clubId) {
        clubService.deleteClub(clubId, currentUserFacade.getCurrentUserId());

        return ApiResponse.<String>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details("Club deleted successfully")
            .build();
    }

    @PostMapping("/{clubId}/join-requests")
    public ResponseEntity<ApiResponse<ClubJoinRequestResponse>> createJoinRequest(
        @PathVariable UUID clubId,
        @Valid @RequestBody ClubJoinRequestCreateRequest request
    ) {
        ClubJoinRequestResponse details =
            clubService.requestToJoin(clubId, currentUserFacade.getCurrentUserId(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.<ClubJoinRequestResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(details)
                .build()
        );
    }

    @PostMapping("/{clubId}/join-requests/{requestId}/approve")
    public ApiResponse<ClubJoinRequestResponse> approveJoinRequest(
        @PathVariable UUID clubId,
        @PathVariable UUID requestId
    ) {
        return ApiResponse.<ClubJoinRequestResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.approveJoinRequest(clubId, requestId, currentUserFacade.getCurrentUserId()))
            .build();
    }

    @PostMapping("/{clubId}/join-requests/{requestId}/reject")
    public ApiResponse<ClubJoinRequestResponse> rejectJoinRequest(
        @PathVariable UUID clubId,
        @PathVariable UUID requestId
    ) {
        return ApiResponse.<ClubJoinRequestResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.rejectJoinRequest(clubId, requestId, currentUserFacade.getCurrentUserId()))
            .build();
    }

    @PostMapping("/{clubId}/members")
    public ResponseEntity<ApiResponse<ClubInvitationResponse>> inviteMember(
        @PathVariable UUID clubId,
        @Valid @RequestBody ClubInviteMemberRequest request
    ) {
        ClubInvitationResponse details =
            clubService.inviteMember(clubId, currentUserFacade.getCurrentUserId(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.<ClubInvitationResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(details)
                .build()
        );
    }

    @PostMapping("/invitations/{invitationId}/accept")
    public ApiResponse<ClubInvitationResponse> acceptInvitation(@PathVariable UUID invitationId) {
        return ApiResponse.<ClubInvitationResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.acceptInvitation(invitationId, currentUserFacade.getCurrentUserId()))
            .build();
    }

    @PostMapping("/invitations/{invitationId}/decline")
    public ApiResponse<ClubInvitationResponse> declineInvitation(@PathVariable UUID invitationId) {
        return ApiResponse.<ClubInvitationResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.declineInvitation(invitationId, currentUserFacade.getCurrentUserId()))
            .build();
    }

    @DeleteMapping("/{clubId}/members/{memberUserId}")
    public ApiResponse<String> removeMember(
        @PathVariable UUID clubId,
        @PathVariable UUID memberUserId
    ) {
        clubService.removeMember(clubId, memberUserId, currentUserFacade.getCurrentUserId());

        return ApiResponse.<String>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details("Club member removed successfully")
            .build();
    }

    @DeleteMapping("/{clubId}/members/me")
    public ApiResponse<String> leaveClub(@PathVariable UUID clubId) {
        clubService.leaveClub(clubId, currentUserFacade.getCurrentUserId());

        return ApiResponse.<String>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details("Left club successfully")
            .build();
    }

    @PutMapping("/{clubId}/members/{memberUserId}/role")
    public ApiResponse<ClubMemberResponse> updateMemberRole(
        @PathVariable UUID clubId,
        @PathVariable UUID memberUserId,
        @Valid @RequestBody ClubMemberRoleUpdateRequest request
    ) {
        return ApiResponse.<ClubMemberResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(clubService.updateMemberRole(clubId, memberUserId, currentUserFacade.getCurrentUserId(), request))
            .build();
    }
}
