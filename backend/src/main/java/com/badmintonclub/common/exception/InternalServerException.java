package com.badmintonclub.common.exception;
import org.springframework.http.HttpStatus;

import java.util.Map;

public class InternalServerException extends ApiException {
    public InternalServerException(String code, String message) {
        super(code, message, HttpStatus.INTERNAL_SERVER_ERROR);
    }
    public InternalServerException(String code, String message, Map<String, Object> details) {
        super(code, message, HttpStatus.INTERNAL_SERVER_ERROR, details);
    }
}
