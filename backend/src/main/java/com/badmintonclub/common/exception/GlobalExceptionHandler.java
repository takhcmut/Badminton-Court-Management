package com.badmintonclub.common.exception;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

    public record FieldViolation(String field, String message) {
    }

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record ErrorResponse(
            Instant timestamp,
            int status,
            String code,
            String message,
            String path,
            String traceId,
            List<FieldViolation> fieldErrors,
            Map<String, Object> details) {
    }

    private String traceId(HttpServletRequest req) {
        String incoming = req.getHeader("X-Trace-Id");
        return (incoming != null && !incoming.isBlank()) ? incoming : UUID.randomUUID().toString();
    }

    @SuppressWarnings("null")
    private ResponseEntity<ErrorResponse> build(HttpServletRequest req, ApiException ex, List<FieldViolation> fields) {
        var body = new ErrorResponse(
                Instant.now(),
                ex.getStatus().value(),
                ex.getCode(),
                ex.getMessage(),
                req.getRequestURI(),
                traceId(req),
                fields == null ? List.of() : fields,
                ex.getDetails() == null ? Map.of() : ex.getDetails());
        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex, HttpServletRequest req) {
        return build(req, ex, extractFieldViolations(ex));
    }

    private List<FieldViolation> extractFieldViolations(ApiException ex) {
        Map<String, Object> details = ex.getDetails();
        if (details == null || details.isEmpty()) {
            return List.of();
        }

        Object raw = details.get("fieldErrors");
        if (!(raw instanceof List<?> items)) {
            Object field = details.get("field");
            Object message = details.get("fieldMessage");
            if (field instanceof String f && message instanceof String m && !f.isBlank() && !m.isBlank()) {
                return List.of(new FieldViolation(f, m));
            }
            return List.of();
        }

        List<FieldViolation> fields = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof FieldViolation violation) {
                fields.add(violation);
            } else if (item instanceof Map<?, ?> map) {
                Object field = map.get("field");
                Object message = map.get("message");
                if (field instanceof String f && message instanceof String m && !f.isBlank() && !m.isBlank()) {
                    fields.add(new FieldViolation(f, m));
                }
            }
        }
        return fields;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<FieldViolation> fields = new ArrayList<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fields.add(new FieldViolation(fe.getField(), fe.getDefaultMessage()));
        }
        return build(req, new BadRequestException("VALIDATION_ERROR", "Invalid request data"), fields);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return build(req, new BadRequestException("BAD_REQUEST", "Invalid JSON payload"), null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        return build(req, new ConflictException("DATA_INTEGRITY", "Data conflict or constraint violation"), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception ex, HttpServletRequest req) {

        String tid = traceId(req);

        log.error(
                "INTERNAL_ERROR traceId={} method={} path={} query={} message={}",
                tid,
                req.getMethod(),
                req.getRequestURI(),
                req.getQueryString(),
                ex.getMessage(),
                ex
        );

        var body = new ErrorResponse(
                Instant.now(),
                500,
                "INTERNAL_ERROR",
                "Internal server error",
                req.getRequestURI(),
                tid,
                List.of(),
                Map.of()
        );

        return ResponseEntity.status(500).body(body);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        if (ex.getRequiredType() == UUID.class) {
            return build(req, new BadRequestException("INVALID_UUID", "Invalid UUID"), null);
        }
        return build(req, new BadRequestException("INVALID_PARAMETER", "Invalid parameter"), null);
    }
}
