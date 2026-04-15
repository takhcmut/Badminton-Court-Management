package com.badmintonclub.modules.auth.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.auth.CurrentUserProfileResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.application.GetCurrentUserProfile;
import com.badmintonclub.modules.auth.application.SearchActiveUsers;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserSearchController {

    private final SearchActiveUsers searchActiveUsers;
    private final GetCurrentUserProfile currentUserProfileQuery;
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
