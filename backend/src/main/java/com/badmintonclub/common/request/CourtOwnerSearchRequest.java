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

    @Size(max = 100, message = "keyword tối đa 100 ký tự")
    private String keyword;

    @Size(max = 60, message = "city tối đa 60 ký tự")
    private String city;

    @Size(max = 60, message = "ward tối đa 60 ký tự")
    private String ward;

    @Pattern(
        regexp = "^(ACTIVE|INACTIVE|MAINTENANCE)?$",
        message = "status only accepts: ACTIVE, INACTIVE, MAINTENANCE"
    )
    private String status;

    @Min(value = 0, message = "page must be >= 0")
    private Integer page = 0;

    @Min(value = 1, message = "size must be >= 1")
    @Max(value = 100, message = "size maximum 100")
    private Integer size = 10;
}