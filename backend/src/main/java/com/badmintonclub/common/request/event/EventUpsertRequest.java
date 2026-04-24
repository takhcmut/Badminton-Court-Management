package com.badmintonclub.common.request.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EventUpsertRequest {

    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    private String description;

    private String eventType = "TOURNAMENT";

    private String organizerType = "COURT";

    private UUID courtId;

    @NotBlank
    @Size(max = 255)
    private String location;

    @NotNull
    @Future
    private OffsetDateTime startDatetime;

    @NotNull
    @Future
    private OffsetDateTime endDatetime;

    @NotNull
    @Min(1)
    private Integer capacity = 20;

    @NotNull
    private OffsetDateTime registrationDeadline;

    private String visibility = "PUBLIC";

    private String rulesNotes;
}
