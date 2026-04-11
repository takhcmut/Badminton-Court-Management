package com.badmintonclub.common.response.club;

import java.util.List;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubFilterOptionsResponse {
    private List<String> skillLevels;
    private List<String> districts;
}
