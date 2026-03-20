package com.badmintonclub.modules.staff.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.modules.staff.application.GetAssignableStaffUsers;
import com.badmintonclub.modules.staff.application.GetCourtStaffAssignments;
import com.badmintonclub.modules.staff.domain.dto.AssignableStaffUserDto;
import com.badmintonclub.modules.staff.domain.dto.CourtStaffAssignmentDto;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class CourtStaffQueryController {

    private final GetAssignableStaffUsers getAssignableStaffUsers;
    private final GetCourtStaffAssignments getCourtStaffAssignments;

    @GetMapping("/api/users/staff")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStaffUsers(
            @RequestParam(required = false) String keyword
    ) {
        List<AssignableStaffUserDto> items = getAssignableStaffUsers.execute(keyword);

        return ResponseEntity.ok(
                ApiResponse.of(
                        "STAFF_USERS_FETCHED",
                        HttpStatus.OK,
                        Map.of("items", items)
                )
        );
    }

    @GetMapping("/api/courts/{courtId}/staff-assignments")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCourtAssignments(
            @PathVariable UUID courtId
    ) {
        List<CourtStaffAssignmentDto> items = getCourtStaffAssignments.execute(courtId);

        return ResponseEntity.ok(
                ApiResponse.of(
                        "COURT_STAFF_ASSIGNMENTS_FETCHED",
                        HttpStatus.OK,
                        Map.of(
                                "courtId", courtId,
                                "items", items
                        )
                )
        );
    }
}