package com.badmintonclub.modules.event.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.event.EventUpsertRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.event.EventResponse;
import com.badmintonclub.common.response.event.EventsListResponse;
import com.badmintonclub.modules.event.application.EventService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @GetMapping
    public ApiResponse<EventsListResponse> list(
            @RequestParam(defaultValue = "discover") String tab,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.of(
                "EVENTS_FETCHED",
                HttpStatus.OK,
                EventsListResponse.builder().items(eventService.list(tab, keyword)).build()
        );
    }

    @GetMapping("/{eventId}")
    public ApiResponse<EventResponse> detail(@PathVariable UUID eventId) {
        return ApiResponse.of("EVENT_FETCHED", HttpStatus.OK, eventService.getDetail(eventId));
    }

    @PostMapping
    public ApiResponse<EventResponse> create(@Valid @RequestBody EventUpsertRequest request) {
        return ApiResponse.of("EVENT_CREATED", HttpStatus.CREATED, eventService.create(request));
    }

    @PutMapping("/{eventId}")
    public ApiResponse<EventResponse> update(
            @PathVariable UUID eventId,
            @Valid @RequestBody EventUpsertRequest request
    ) {
        return ApiResponse.of("EVENT_UPDATED", HttpStatus.OK, eventService.update(eventId, request));
    }

    @PatchMapping("/{eventId}/cancel")
    public ApiResponse<EventResponse> cancel(@PathVariable UUID eventId) {
        return ApiResponse.of("EVENT_CANCELLED", HttpStatus.OK, eventService.cancel(eventId));
    }

    @PostMapping("/{eventId}/join")
    public ApiResponse<EventResponse> join(@PathVariable UUID eventId) {
        return ApiResponse.of("EVENT_JOINED", HttpStatus.OK, eventService.join(eventId));
    }

    @PostMapping("/{eventId}/registrations/cancel")
    public ApiResponse<EventResponse> cancelRegistration(@PathVariable UUID eventId) {
        return ApiResponse.of("EVENT_REGISTRATION_CANCELLED", HttpStatus.OK, eventService.cancelMyRegistration(eventId));
    }

    @DeleteMapping("/{eventId}/participants/{registrationId}")
    public ApiResponse<EventResponse> removeParticipant(
            @PathVariable UUID eventId,
            @PathVariable UUID registrationId
    ) {
        return ApiResponse.of(
                "EVENT_PARTICIPANT_REMOVED",
                HttpStatus.OK,
                eventService.removeParticipant(eventId, registrationId)
        );
    }

    @PostMapping("/{eventId}/participants/{registrationId}/check-in")
    public ApiResponse<EventResponse> checkInParticipant(
            @PathVariable UUID eventId,
            @PathVariable UUID registrationId
    ) {
        return ApiResponse.of(
                "EVENT_PARTICIPANT_CHECKED_IN",
                HttpStatus.OK,
                eventService.checkInParticipant(eventId, registrationId)
        );
    }
}
