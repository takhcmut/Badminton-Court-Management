package com.badmintonclub.common.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourtOwnerSearchRequest {

    @Size(max = 100, message = "keyword must be <= 100 characters")
    private String keyword;

    @Size(max = 60, message = "city must be <= 60 characters")
    private String city;

    @Size(max = 60, message = "ward must be <= 60 characters")
    private String ward;

    @Size(max = 60, message = "district must be <= 60 characters")
    private String district;

    @Pattern(
        regexp = "^(ACTIVE|INACTIVE|MAINTENANCE)?$",
        message = "status only accepts: ACTIVE, INACTIVE, MAINTENANCE"
    )
    private String status;

    @Min(value = 0, message = "page must be >= 0")
    private Integer page = 0;

    @Min(value = 1, message = "size must be >= 1")
<<<<<<< HEAD
    @Max(value = 100, message = "size maximum 100")
=======
    @Max(value = 100, message = "size must be <= 100")
>>>>>>> f8dd6bb (feat/club&fix)
    private Integer size = 10;
}
