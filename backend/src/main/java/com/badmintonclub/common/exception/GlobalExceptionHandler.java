package com.badmintonclub.common.exception;

import jakarta.servlet.http.HttpServletRequest;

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

import java.util.List;
import java.util.Map;
import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;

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

    // ===== Custom ApiException => 400/404/409/500=====
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex, HttpServletRequest req) {
        return build(req, ex, null);
    }

    // ===== Bean Validation => 400 =====
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<FieldViolation> fields = new ArrayList<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fields.add(new FieldViolation(fe.getField(), fe.getDefaultMessage()));
        }
        return build(req, new BadRequestException("VALIDATION_ERROR", "Dữ liệu không hợp lệ"), fields);
    }

    // ===== JSON error => 400 =====
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return build(req, new BadRequestException("BAD_REQUEST", "JSON không hợp lệ"), null);
    }

    // ===== DB constraint => 409 || This is resources error ! =====
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        return build(req, new ConflictException("DATA_INTEGRITY", "Xung đột dữ liệu hoặc vi phạm ràng buộc"), null);
    }

    // ===== Fallback 500 =====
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
                "Lỗi hệ thống",
                req.getRequestURI(),
                tid,
                List.of(),
                Map.of()
        );

        return ResponseEntity.status(500).body(body);
    }

    // ===== PathVariable / RequestParam sai kiểu dữ liệu (ví dụ: UUID không hợp lệ) => 400 =====
    // Xử lý các trường hợp Spring không convert được tham số đầu vào
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,HttpServletRequest req) {
        if (ex.getRequiredType() == UUID.class) {
            return build(req, new BadRequestException("INVALID_UUID", "UUID không hợp lệ"), null);
        }
        // Các trường hợp sai kiểu dữ liệu khác
        return build(req, new BadRequestException("INVALID_PARAMETER","Tham số không hợp lệ"),null);
    }
}
