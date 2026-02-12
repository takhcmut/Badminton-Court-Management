package com.badmintonclub.common.exception;
import org.springframework.http.HttpStatus;

import java.util.Map;

public abstract class ApiException extends RuntimeException {
    private final String code;
    private final HttpStatus status;
    private final Map<String, Object> details;

    protected ApiException(String code, String message, HttpStatus status) {
        this(code, message, status, Map.of());
    }
    // chuyển sang template
    protected ApiException(String code, String message, HttpStatus status, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.status = status;
        this.details = details == null ? Map.of() : details;
    }

    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
    public Map<String, Object> getDetails() { return details; }
}
