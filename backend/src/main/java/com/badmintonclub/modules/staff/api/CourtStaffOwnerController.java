package com.badmintonclub.modules.staff.api;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.staff.AssignCourtStaffRequest;
import com.badmintonclub.common.request.staff.AssignStaffTagRequest;
import com.badmintonclub.common.request.staff.DeactivateCourtStaffRequest;
import com.badmintonclub.common.request.staff.RemoveStaffTagRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.modules.staff.application.AssignCourtStaff;
import com.badmintonclub.modules.staff.application.AssignStaffTag;
import com.badmintonclub.modules.staff.application.DeactivateCourtStaff;
import com.badmintonclub.modules.staff.application.RemoveStaffTag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/courts")
@RequiredArgsConstructor
public class CourtStaffOwnerController {

    private final AssignCourtStaff assignCourtStaff;
    private final DeactivateCourtStaff deactivateCourtStaff;
    private final AssignStaffTag assignStaffTag;
    private final RemoveStaffTag removeStaffTag;

    @PostMapping("/{courtId}/staff-assignments")
    public ResponseEntity<ApiResponse<Map<String, Object>>> assignStaff(
            @PathVariable UUID courtId,
            @Valid @RequestBody AssignCourtStaffRequest request
    ) {
        var saved = assignCourtStaff.execute(courtId, request.getActorId(), request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of(
                        "ASSIGN_STAFF_SUCCESS",
                        HttpStatus.CREATED,
                        Map.of(
                                "assignmentId", saved.getId(),
                                "courtId", saved.getCourt().getId(),
                                "userId", saved.getUser().getId(),
                                "isActive", saved.getIsActive()
                        )
                ));
    }

    @PatchMapping("/staff-assignments/{assignmentId}/deactivate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deactivateStaff(
            @PathVariable UUID assignmentId,
            @RequestBody(required = false) DeactivateCourtStaffRequest request
    ) {
        UUID actorId = request != null ? request.getActorId() : null;
        String note = request != null ? request.getNote() : null;

        deactivateCourtStaff.execute(assignmentId, actorId, note);

        return ResponseEntity.ok(
                ApiResponse.of(
                        "DEACTIVATE_STAFF_SUCCESS",
                        HttpStatus.OK,
                        Map.of("assignmentId", assignmentId)
                )
        );
    }

    @PostMapping("/staff-assignments/{assignmentId}/tags")
    public ResponseEntity<ApiResponse<Map<String, Object>>> assignTag(
            @PathVariable UUID assignmentId,
            @Valid @RequestBody AssignStaffTagRequest request
    ) {
        assignStaffTag.execute(assignmentId, request.getTagId(), request.getActorId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of(
                        "ASSIGN_STAFF_TAG_SUCCESS",
                        HttpStatus.CREATED,
                        Map.of(
                                "assignmentId", assignmentId,
                                "tagId", request.getTagId()
                        )
                ));
    }

    @DeleteMapping("/staff-assignments/{assignmentId}/tags")
    public ResponseEntity<ApiResponse<Map<String, Object>>> removeTag(
            @PathVariable UUID assignmentId,
            @Valid @RequestBody RemoveStaffTagRequest request
    ) {
        removeStaffTag.execute(assignmentId, request.getTagId(), request.getActorId());

        return ResponseEntity.ok(
                ApiResponse.of(
                        "REMOVE_STAFF_TAG_SUCCESS",
                        HttpStatus.OK,
                        Map.of(
                                "assignmentId", assignmentId,
                                "tagId", request.getTagId()
                        )
                )
        );
    }
}