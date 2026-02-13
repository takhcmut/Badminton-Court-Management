package com.badmintonclub.common.exception;

import com.badmintonclub.common.exception.GlobalExceptionHandler.ErrorResponse;
import com.badmintonclub.common.exception.GlobalExceptionHandler.FieldViolation;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link GlobalExceptionHandler}.
 *
 * Validates that every exception type handled by the global handler produces
 * the correct HTTP status, error code, message, field errors, and trace-id
 * behaviour as defined in the project's error-response contract.
 *
 * Test categories:
 *  1. ApiException subclasses → correct status + code propagation
 *  2. MethodArgumentNotValidException → 400 + field violations list
 *  3. HttpMessageNotReadableException → 400 BAD_REQUEST
 *  4. DataIntegrityViolationException → 409 CONFLICT
 *  5. Generic Exception → 500 INTERNAL_ERROR
 *  6. Trace-id: incoming header vs auto-generated UUID
 */
@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getHeader("X-Trace-Id")).thenReturn(null); // default: no incoming trace
    }

    // =========================================================
    // 1. ApiException subclass handling
    // =========================================================
    @Nested
    @DisplayName("handleApi — ApiException subclasses")
    class ApiExceptionHandling {

        @Test
        @DisplayName("BadRequestException → 400 with correct code")
        void badRequest() {
            var ex = new BadRequestException("INVALID_INPUT", "Bad input");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(resp.getBody()).isNotNull();
            assertThat(resp.getBody().status()).isEqualTo(400);
            assertThat(resp.getBody().code()).isEqualTo("INVALID_INPUT");
            assertThat(resp.getBody().message()).isEqualTo("Bad input");
            assertThat(resp.getBody().path()).isEqualTo("/api/test");
        }

        @Test
        @DisplayName("NotFoundException → 404")
        void notFound() {
            var ex = new NotFoundException("NOT_FOUND", "Resource not found");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(resp.getBody().status()).isEqualTo(404);
            assertThat(resp.getBody().code()).isEqualTo("NOT_FOUND");
        }

        @Test
        @DisplayName("ConflictException → 409")
        void conflict() {
            var ex = new ConflictException("DUPLICATE", "Already exists");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(resp.getBody().status()).isEqualTo(409);
            assertThat(resp.getBody().code()).isEqualTo("DUPLICATE");
        }

        @Test
        @DisplayName("InternalServerException → 500")
        void internalServer() {
            var ex = new InternalServerException("INTERNAL_ERROR", "Oops");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(resp.getBody().status()).isEqualTo(500);
            assertThat(resp.getBody().code()).isEqualTo("INTERNAL_ERROR");
        }

        @Test
        @DisplayName("ErrorResponse should have empty fieldErrors for ApiException")
        void noFieldErrors() {
            var ex = new BadRequestException("CODE", "msg");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getBody().fieldErrors()).isEmpty();
        }

        @Test
        @DisplayName("ErrorResponse should have empty details when none provided")
        void emptyDetails() {
            var ex = new NotFoundException("CODE", "msg");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getBody().details()).isEmpty();
        }
    }

    // =========================================================
    // 2. Bean Validation errors
    // =========================================================
    @Nested
    @DisplayName("handleValidation — MethodArgumentNotValidException")
    class ValidationHandling {

        @Test
        @DisplayName("should return 400 with VALIDATION_ERROR code and field violations")
        void validationErrors() {
            // Build a binding result with field errors
            var bindingResult = new BeanPropertyBindingResult(new Object(), "request");
            bindingResult.addError(new FieldError("request", "email", "must not be blank"));
            bindingResult.addError(new FieldError("request", "password", "must be at least 8 characters"));

            var ex = new MethodArgumentNotValidException(null, bindingResult);
            ResponseEntity<ErrorResponse> resp = handler.handleValidation(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(resp.getBody().code()).isEqualTo("VALIDATION_ERROR");
            assertThat(resp.getBody().fieldErrors()).hasSize(2);
            assertThat(resp.getBody().fieldErrors())
                    .extracting(FieldViolation::field)
                    .containsExactlyInAnyOrder("email", "password");
            assertThat(resp.getBody().fieldErrors())
                    .extracting(FieldViolation::message)
                    .containsExactlyInAnyOrder("must not be blank", "must be at least 8 characters");
        }

        @Test
        @DisplayName("should return empty fieldErrors when no field errors exist")
        void noFieldErrors() {
            var bindingResult = new BeanPropertyBindingResult(new Object(), "request");
            var ex = new MethodArgumentNotValidException(null, bindingResult);
            ResponseEntity<ErrorResponse> resp = handler.handleValidation(ex, request);

            assertThat(resp.getBody().fieldErrors()).isEmpty();
        }
    }

    // =========================================================
    // 3. Malformed JSON body
    // =========================================================
    @Nested
    @DisplayName("handleNotReadable — HttpMessageNotReadableException")
    class NotReadableHandling {

        @Test
        @DisplayName("should return 400 with BAD_REQUEST code")
        void malformedJson() {
            var inputMessage = new MockHttpInputMessage("bad json".getBytes(StandardCharsets.UTF_8));
            var ex = new HttpMessageNotReadableException("Could not read", inputMessage);
            ResponseEntity<ErrorResponse> resp = handler.handleNotReadable(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(resp.getBody().code()).isEqualTo("BAD_REQUEST");
        }
    }

    // =========================================================
    // 4. Data integrity violation (DB constraint)
    // =========================================================
    @Nested
    @DisplayName("handleIntegrity — DataIntegrityViolationException")
    class IntegrityHandling {

        @Test
        @DisplayName("should return 409 with DATA_INTEGRITY code")
        void constraintViolation() {
            var ex = new DataIntegrityViolationException("unique constraint violated");
            ResponseEntity<ErrorResponse> resp = handler.handleIntegrity(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(resp.getBody().code()).isEqualTo("DATA_INTEGRITY");
            assertThat(resp.getBody().status()).isEqualTo(409);
        }
    }

    // =========================================================
    // 5. Generic / unexpected exception
    // =========================================================
    @Nested
    @DisplayName("handleOther — Unhandled exceptions")
    class GenericHandling {

        @Test
        @DisplayName("should return 500 with INTERNAL_ERROR code")
        void unexpectedException() {
            var ex = new RuntimeException("something unexpected");
            ResponseEntity<ErrorResponse> resp = handler.handleOther(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(resp.getBody().code()).isEqualTo("INTERNAL_ERROR");
            assertThat(resp.getBody().status()).isEqualTo(500);
        }

        @Test
        @DisplayName("NullPointerException → 500")
        void npe() {
            var ex = new NullPointerException("null ref");
            ResponseEntity<ErrorResponse> resp = handler.handleOther(ex, request);

            assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // =========================================================
    // 6. Trace-id behaviour
    // =========================================================
    @Nested
    @DisplayName("Trace-id handling")
    class TraceIdHandling {

        @Test
        @DisplayName("should auto-generate UUID trace-id when no header present")
        void autoGeneratedTraceId() {
            when(request.getHeader("X-Trace-Id")).thenReturn(null);
            var ex = new BadRequestException("CODE", "msg");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getBody().traceId()).isNotBlank();
            // UUID format: 8-4-4-4-12
            assertThat(resp.getBody().traceId()).matches(
                    "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
        }

        @Test
        @DisplayName("should use incoming X-Trace-Id header when present")
        void incomingTraceId() {
            when(request.getHeader("X-Trace-Id")).thenReturn("my-custom-trace-123");
            var ex = new NotFoundException("CODE", "msg");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getBody().traceId()).isEqualTo("my-custom-trace-123");
        }

        @Test
        @DisplayName("should auto-generate trace-id when header is blank")
        void blankHeaderTraceId() {
            when(request.getHeader("X-Trace-Id")).thenReturn("   ");
            var ex = new ConflictException("CODE", "msg");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getBody().traceId()).doesNotContain("   ");
            assertThat(resp.getBody().traceId()).isNotBlank();
        }
    }

    // =========================================================
    // 7. ErrorResponse / FieldViolation record structure
    // =========================================================
    @Nested
    @DisplayName("Response record structure")
    class ResponseStructure {

        @Test
        @DisplayName("ErrorResponse timestamp should not be null")
        void timestampPresent() {
            var ex = new BadRequestException("CODE", "msg");
            ResponseEntity<ErrorResponse> resp = handler.handleApi(ex, request);

            assertThat(resp.getBody().timestamp()).isNotNull();
        }

        @Test
        @DisplayName("FieldViolation record holds field and message")
        void fieldViolationRecord() {
            var fv = new FieldViolation("email", "required");
            assertThat(fv.field()).isEqualTo("email");
            assertThat(fv.message()).isEqualTo("required");
        }
    }
}
