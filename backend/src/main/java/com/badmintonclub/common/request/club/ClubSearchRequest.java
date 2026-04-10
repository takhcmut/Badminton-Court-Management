package com.badmintonclub.common.request.club;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClubSearchRequest {

    private String keyword;
    private String skillLevel;
    private String district;

    @Min(value = 0, message = "Page must be >= 0")
    private int page = 0;

    @Min(value = 1, message = "Size must be >= 1")
    @Max(value = 50, message = "Size must be <= 50")
    private int size = 12;
}
