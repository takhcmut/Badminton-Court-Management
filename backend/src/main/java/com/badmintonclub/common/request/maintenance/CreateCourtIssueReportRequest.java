package com.badmintonclub.common.request.maintenance;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.badmintonclub.modules.maintenance.domain.model.CourtIssueSeverity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCourtIssueReportRequest {

    @NotNull(message = "Court is required")
    private UUID courtId;

    @NotBlank(message = "Issue type is required")
    @Size(max = 80, message = "Issue type must be <= 80 characters")
    private String issueType;

    @NotNull(message = "Severity is required")
    private CourtIssueSeverity severity;

    @NotBlank(message = "Description is required")
    @Size(max = 2000, message = "Description must be <= 2000 characters")
    private String description;

    @Size(max = 5, message = "You can upload up to 5 photos")
    private List<
        @NotBlank(message = "Photo URL must not be blank")
        @Size(max = 2000, message = "Photo URL must be <= 2000 characters")
        String
    > photoUrls = new ArrayList<>();
}
