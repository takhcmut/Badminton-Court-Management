package com.badmintonclub.common.request.club;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClubUpsertRequest {

    @NotBlank(message = "Club name is required")
    @Size(max = 200, message = "Club name must be <= 200 characters")
    private String name;

    @NotBlank(message = "Description is required")
    @Size(max = 2000, message = "Description must be <= 2000 characters")
    private String description;

    @Size(max = 120, message = "Province must be <= 120 characters")
    private String city;

    @Size(max = 120, message = "District must be <= 120 characters")
    private String district;

    @NotBlank(message = "Skill level is required")
    @Size(max = 60, message = "Skill level must be <= 60 characters")
    private String skillLevel;

    @Size(max = 40, message = "Join approval mode must be <= 40 characters")
    private String joinApprovalMode;

    @Size(max = 255, message = "Schedule must be <= 255 characters")
    private String scheduleText;

    @Size(max = 255, message = "Contact info must be <= 255 characters")
    private String contactInfo;

    @Size(max = 2000, message = "Club rules must be <= 2000 characters")
    private String clubRules;

    @Size(max = 2000, message = "Image URL must be <= 2000 characters")
    private String imageUrl;
}
