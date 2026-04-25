package com.badmintonclub.common.response.event;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EventResponse {
    private UUID id;
    private String title;
    private String description;
    private String eventType;
    private String organizerType;
    private UUID organizerUserId;
    private String organizerName;
    private UUID courtId;
    private String courtName;
    private String location;
    private OffsetDateTime startDatetime;
    private OffsetDateTime endDatetime;
    private Integer capacity;
    private OffsetDateTime registrationDeadline;
    private String visibility;
    private String rulesNotes;
    private String status;
    private Integer registeredCount;
    private Integer cancelledCount;
    private Integer spotsLeft;
    private Boolean isOwner;
    private Boolean canManage;
    private Boolean canEdit;
    private Boolean canCancel;
    private Boolean canJoin;
    private Boolean isRegistered;
    private List<EventParticipantResponse> participants;
}
