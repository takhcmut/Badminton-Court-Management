package com.badmintonclub.common.exception;
import org.springframework.http.HttpStatus;

import java.util.Map;

public class NotFoundException extends ApiException {
    public NotFoundException(String code, String message) {
        super(code, message, HttpStatus.NOT_FOUND);
    }
    public NotFoundException(String code, String message, Map<String, Object> details) {
        super(code, message, HttpStatus.NOT_FOUND, details);
    }
}
