package com.badmintonclub.modules.auth.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.modules.auth.application.SearchActiveUsers;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserSearchController {

    private final SearchActiveUsers searchActiveUsers;

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Map<String, Object>>> searchUsers(
            @RequestParam(required = false) String keyword
    ) {
        List<Map<String, Object>> users = searchActiveUsers.execute(keyword);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("USERS_SEARCHED")
                .details(Map.of(
                        "success", true,
                        "items", users
                ))
                .build();

        return ResponseEntity.ok(response);
    }
}