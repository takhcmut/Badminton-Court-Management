package com.badmintonclub.common.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
public class CourtAvailabilityResponse {
    private UUID courtId;
    private String date;
    @Builder.Default
    private List<CourtSlotResponse> slots = new ArrayList<>();
}