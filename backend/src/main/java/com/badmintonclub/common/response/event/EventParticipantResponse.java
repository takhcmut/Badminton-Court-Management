package com.badmintonclub.common.response.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EventParticipantResponse {
    private UUID registrationId;
    private UUID userId;
    private String name;
    private String email;
    private String initials;
    private OffsetDateTime registeredAt;
    private OffsetDateTime checkedInAt;
}
