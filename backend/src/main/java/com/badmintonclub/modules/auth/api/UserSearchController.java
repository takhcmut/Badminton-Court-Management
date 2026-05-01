package com.badmintonclub.modules.auth.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.auth.UpdateUserNotificationPreferencesRequest;
import com.badmintonclub.common.request.auth.UpdateUserSkillLevelRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.auth.CurrentUserProfileResponse;
import com.badmintonclub.common.response.auth.UserNotificationPreferencesResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.application.GetCurrentUserProfile;
import com.badmintonclub.modules.auth.application.SearchActiveUsers;
import com.badmintonclub.modules.auth.application.UpdateCurrentUserSkillLevel;
import com.badmintonclub.modules.auth.application.UserNotificationPreferencesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserSearchController {

    private final SearchActiveUsers searchActiveUsers;
    private final GetCurrentUserProfile currentUserProfileQuery;
    private final UpdateCurrentUserSkillLevel updateCurrentUserSkillLevel;
    private final UserNotificationPreferencesService userNotificationPreferencesService;
    private final CurrentUserFacade currentUserFacade;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<CurrentUserProfileResponse>> getCurrentUserProfile() {
        CurrentUserProfileResponse details = currentUserProfileQuery.execute(currentUserFacade.getCurrentUserId());

        ApiResponse<CurrentUserProfileResponse> response = ApiResponse.<CurrentUserProfileResponse>builder()
            .code("CURRENT_USER_PROFILE_FETCHED")
            .status(HttpStatus.OK)
            .details(details)
            .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me/preferences")
    public ResponseEntity<ApiResponse<UserNotificationPreferencesResponse>> getCurrentUserPreferences() {
        UserNotificationPreferencesResponse details = userNotificationPreferencesService.getPreferences(
            currentUserFacade.getCurrentUserId()
        );

        ApiResponse<UserNotificationPreferencesResponse> response =
            ApiResponse.<UserNotificationPreferencesResponse>builder()
                .code("CURRENT_USER_PREFERENCES_FETCHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @PutMapping("/me/preferences")
    public ResponseEntity<ApiResponse<UserNotificationPreferencesResponse>> updateCurrentUserPreferences(
        @RequestBody UpdateUserNotificationPreferencesRequest request
    ) {
        UserNotificationPreferencesResponse details = userNotificationPreferencesService.updatePreferences(
            currentUserFacade.getCurrentUserId(),
            request
        );

        ApiResponse<UserNotificationPreferencesResponse> response =
            ApiResponse.<UserNotificationPreferencesResponse>builder()
                .code("CURRENT_USER_PREFERENCES_UPDATED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @PutMapping("/me/skill-level")
    public ResponseEntity<ApiResponse<CurrentUserProfileResponse>> updateCurrentUserSkillLevel(
        @Valid @RequestBody UpdateUserSkillLevelRequest request
    ) {
        CurrentUserProfileResponse details = updateCurrentUserSkillLevel.execute(
            currentUserFacade.getCurrentUserId(),
            request.skillLevel()
        );

        ApiResponse<CurrentUserProfileResponse> response =
            ApiResponse.<CurrentUserProfileResponse>builder()
                .code("CURRENT_USER_SKILL_LEVEL_UPDATED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Map<String, Object>>> searchUsers(
            @RequestParam(required = false) String keyword
    ) {
        List<Map<String, Object>> users = searchActiveUsers.execute(keyword);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("USERS_SEARCHED")
                .status(HttpStatus.OK)
                .details(Map.of(
                        "success", true,
                        "items", users
                ))
                .build();

        return ResponseEntity.ok(response);
    }
}
