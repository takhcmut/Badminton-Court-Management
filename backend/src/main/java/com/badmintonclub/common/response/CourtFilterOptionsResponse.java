package com.badmintonclub.common.response;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourtFilterOptionsResponse {
    private List<String> cities;
    private Map<String, List<String>> districtsByCity;
    private Map<String, List<String>> wardsByCity;
    private List<String> statuses;
}