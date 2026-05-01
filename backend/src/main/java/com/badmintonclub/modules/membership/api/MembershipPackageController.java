package com.badmintonclub.modules.membership.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.membership.CreateMembershipPackageRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.membership.MembershipPackageResponse;
import com.badmintonclub.common.response.membership.MembershipSubscriptionResponse;
import com.badmintonclub.modules.membership.application.MembershipPackageService;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MembershipPackageController {

    private final MembershipPackageService membershipPackageService;

    @GetMapping("/membership-packages")
    public ApiResponse<List<MembershipPackageResponse>> listAvailable() {
        return ApiResponse.of(
                "MEMBERSHIP_PACKAGES_FETCHED",
                HttpStatus.OK,
                membershipPackageService.listAvailablePackages()
        );
    }

    @GetMapping("/membership-subscriptions/me")
    public ApiResponse<List<MembershipSubscriptionResponse>> listMine() {
        return ApiResponse.of(
                "MEMBERSHIP_SUBSCRIPTIONS_FETCHED",
                HttpStatus.OK,
                membershipPackageService.listMySubscriptions()
        );
    }

    @PostMapping("/membership-packages/{packageId}/subscribe")
    public ApiResponse<MembershipSubscriptionResponse> subscribe(
            @PathVariable UUID packageId,
            HttpServletRequest request
    ) {
        return ApiResponse.of(
                "MEMBERSHIP_SUBSCRIBED",
                HttpStatus.OK,
                membershipPackageService.subscribe(packageId, request.getRemoteAddr())
        );
    }

    @PostMapping("/membership-subscriptions/{subscriptionId}/cancel")
    public ApiResponse<MembershipSubscriptionResponse> cancelSubscription(@PathVariable UUID subscriptionId) {
        return ApiResponse.of(
                "MEMBERSHIP_SUBSCRIPTION_CANCELLED",
                HttpStatus.OK,
                membershipPackageService.cancelSubscription(subscriptionId)
        );
    }

    @GetMapping("/owner/membership-packages")
    public ApiResponse<List<MembershipPackageResponse>> listOwnerPackages() {
        return ApiResponse.of(
                "OWNER_MEMBERSHIP_PACKAGES_FETCHED",
                HttpStatus.OK,
                membershipPackageService.listOwnerPackages()
        );
    }

    @PostMapping("/owner/membership-packages")
    public ApiResponse<MembershipPackageResponse> createOwnerPackage(
            @Valid @RequestBody CreateMembershipPackageRequest request
    ) {
        return ApiResponse.of(
                "OWNER_MEMBERSHIP_PACKAGE_CREATED",
                HttpStatus.CREATED,
                membershipPackageService.createPackage(request)
        );
    }

    @DeleteMapping("/owner/membership-packages/{packageId}")
    public ApiResponse<Void> deleteOwnerPackage(@PathVariable UUID packageId) {
        membershipPackageService.deletePackage(packageId);
        return ApiResponse.of(
                "OWNER_MEMBERSHIP_PACKAGE_DELETED",
                HttpStatus.OK,
                null
        );
    }
}
