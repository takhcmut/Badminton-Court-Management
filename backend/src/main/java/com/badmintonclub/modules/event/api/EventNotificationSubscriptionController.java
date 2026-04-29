package com.badmintonclub.modules.event.api;

import com.badmintonclub.common.request.event.EventNotificationSubscriptionRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.event.EventNotificationSubscriptionResponse;
import com.badmintonclub.modules.event.application.EventNotificationSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/events/{eventId}/notification-subscription")
@RequiredArgsConstructor
public class EventNotificationSubscriptionController {

    private final EventNotificationSubscriptionService subscriptionService;

    @GetMapping
    public ApiResponse<EventNotificationSubscriptionResponse> get(@PathVariable UUID eventId) {
        return ApiResponse.of(
                "EVENT_NOTIFICATION_SUBSCRIPTION_FETCHED",
                HttpStatus.OK,
                subscriptionService.getSubscription(eventId)
        );
    }

    @PostMapping
    public ApiResponse<EventNotificationSubscriptionResponse> subscribe(
            @PathVariable UUID eventId,
            @RequestBody EventNotificationSubscriptionRequest request
    ) {
        return ApiResponse.of(
                "EVENT_NOTIFICATION_SUBSCRIPTION_SAVED",
                HttpStatus.OK,
                subscriptionService.saveSubscription(eventId, request)
        );
    }

    @PutMapping
    public ApiResponse<EventNotificationSubscriptionResponse> update(
            @PathVariable UUID eventId,
            @RequestBody EventNotificationSubscriptionRequest request
    ) {
        return subscribe(eventId, request);
    }

    @DeleteMapping
    public ApiResponse<EventNotificationSubscriptionResponse> unsubscribe(@PathVariable UUID eventId) {
        return ApiResponse.of(
                "EVENT_NOTIFICATION_SUBSCRIPTION_REMOVED",
                HttpStatus.OK,
                subscriptionService.deleteSubscription(eventId)
        );
    }
}
