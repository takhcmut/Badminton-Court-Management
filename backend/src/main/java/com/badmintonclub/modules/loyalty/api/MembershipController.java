package com.badmintonclub.modules.loyalty.api;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.loyalty.MembershipResponse;
import com.badmintonclub.common.response.loyalty.XpActivityResponse;
import com.badmintonclub.modules.loyalty.application.MembershipService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class MembershipController {

    private final MembershipService membershipService;

    @GetMapping("/membership")
    public ApiResponse<MembershipResponse> membership() {
        return ApiResponse.of("MEMBERSHIP_FETCHED", HttpStatus.OK, membershipService.getMyMembership());
    }

    @GetMapping("/xp-activities")
    public ApiResponse<List<XpActivityResponse>> xpActivities() {
        return ApiResponse.of("XP_ACTIVITIES_FETCHED", HttpStatus.OK, membershipService.getMyXpActivities());
    }
}
