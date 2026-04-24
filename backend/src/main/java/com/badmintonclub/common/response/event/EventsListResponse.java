package com.badmintonclub.common.response.event;

import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EventsListResponse {
    private List<EventResponse> items;
}
