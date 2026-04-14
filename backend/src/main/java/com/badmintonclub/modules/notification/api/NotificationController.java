package com.badmintonclub.modules.notification.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.notification.NotificationInboxResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.notification.application.NotificationInboxService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationInboxService notificationInboxService;
    private final CurrentUserFacade currentUserFacade;

    @GetMapping
    public ApiResponse<NotificationInboxResponse> getInbox() {
        NotificationInboxResponse details = notificationInboxService.getInbox(currentUserFacade.getCurrentUserId());

        return ApiResponse.<NotificationInboxResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(details)
            .build();
    }

    @PostMapping("/mark-all-read")
    public ApiResponse<NotificationInboxResponse> markAllAsRead() {
        NotificationInboxResponse details = notificationInboxService.markAllAsRead(currentUserFacade.getCurrentUserId());

        return ApiResponse.<NotificationInboxResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(details)
            .build();
    }

    @PostMapping("/{notificationId}/read")
    public ApiResponse<NotificationInboxResponse> markAsRead(@PathVariable UUID notificationId) {
        NotificationInboxResponse details = notificationInboxService.markAsRead(
            currentUserFacade.getCurrentUserId(),
            notificationId
        );

        return ApiResponse.<NotificationInboxResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(details)
            .build();
    }
}
