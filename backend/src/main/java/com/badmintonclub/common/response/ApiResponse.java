package com.badmintonclub.common.response;

import org.springframework.http.HttpStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApiResponse<T> {
	private String code;
    private HttpStatus status;
    private T details;
}
