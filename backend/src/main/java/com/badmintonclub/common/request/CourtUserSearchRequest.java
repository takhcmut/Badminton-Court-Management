package com.badmintonclub.common.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourtUserSearchRequest {

    @Size(max = 100, message = "keyword tối đa 100 ký tự")
    private String keyword;

    @Size(max = 60, message = "city tối đa 100 ký tự")
    private String city;

    @Size(max = 60, message = "ward tối đa 100 ký tự")
    private String ward;

    @Pattern(regexp = "^(ACTIVE|INACTIVE|MAINTENANCE)?$", message = "status chỉ nhận: ACTIVE, INACTIVE, PENDING")
    private String status;

    @Min(value = 0, message = "minRate phải >= 0")
    private BigDecimal minRate;

    @Min(value = 0, message = "maxRate phải >= 0")
    private BigDecimal maxRate;

    @Min(value = 0, message = "page phải >= 0")
    private Integer page = 0;

    @Min(value = 1, message = "size phải >= 1")
    @Max(value = 100, message = "size tối đa 100")
    private Integer size = 10;
}