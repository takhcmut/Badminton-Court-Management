package com.badmintonclub.common.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link ApiException} and all concrete subclasses:
 * {@link BadRequestException}, {@link NotFoundException},
 * {@link ConflictException}, {@link InternalServerException}.
 *
 * Covers:
 *  - Correct HTTP status mapping per exception type
 *  - Error code and message propagation
 *  - Details map (with and without extra details)
 *  - Inheritance hierarchy (all extend ApiException → RuntimeException)
 */
@DisplayName("ApiException hierarchy")
class ApiExceptionTest {

    // =========================================================
    // BadRequestException (400)
    // =========================================================
    @Nested
    @DisplayName("BadRequestException (400)")
    class BadRequestTests {

        @Test
        @DisplayName("should carry code, message, and HTTP 400")
        void basicFields() {
            var ex = new BadRequestException("INVALID_INPUT", "Email is required");

            assertThat(ex.getCode()).isEqualTo("INVALID_INPUT");
            assertThat(ex.getMessage()).isEqualTo("Email is required");
            assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(ex.getDetails()).isEmpty();
        }

        @Test
        @DisplayName("should include extra details map when provided")
        void withDetails() {
            Map<String, Object> details = Map.of("field", "email", "constraint", "not_blank");
            var ex = new BadRequestException("VALIDATION_ERROR", "Validation failed", details);

            assertThat(ex.getDetails()).containsEntry("field", "email");
            assertThat(ex.getDetails()).containsEntry("constraint", "not_blank");
        }

        @Test
        @DisplayName("should be an instance of ApiException and RuntimeException")
        void inheritance() {
            var ex = new BadRequestException("CODE", "msg");
            assertThat(ex).isInstanceOf(ApiException.class);
            assertThat(ex).isInstanceOf(RuntimeException.class);
        }
    }

    // =========================================================
    // NotFoundException (404)
    // =========================================================
    @Nested
    @DisplayName("NotFoundException (404)")
    class NotFoundTests {

        @Test
        @DisplayName("should carry code, message, and HTTP 404")
        void basicFields() {
            var ex = new NotFoundException("USER_NOT_FOUND", "User does not exist");

            assertThat(ex.getCode()).isEqualTo("USER_NOT_FOUND");
            assertThat(ex.getMessage()).isEqualTo("User does not exist");
            assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(ex.getDetails()).isEmpty();
        }

        @Test
        @DisplayName("should include extra details map when provided")
        void withDetails() {
            Map<String, Object> details = Map.of("userId", 42);
            var ex = new NotFoundException("USER_NOT_FOUND", "Not found", details);

            assertThat(ex.getDetails()).containsEntry("userId", 42);
        }
    }

    // =========================================================
    // ConflictException (409)
    // =========================================================
    @Nested
    @DisplayName("ConflictException (409)")
    class ConflictTests {

        @Test
        @DisplayName("should carry code, message, and HTTP 409")
        void basicFields() {
            var ex = new ConflictException("DUPLICATE_EMAIL", "Email already registered");

            assertThat(ex.getCode()).isEqualTo("DUPLICATE_EMAIL");
            assertThat(ex.getMessage()).isEqualTo("Email already registered");
            assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(ex.getDetails()).isEmpty();
        }

        @Test
        @DisplayName("should include extra details map when provided")
        void withDetails() {
            Map<String, Object> details = Map.of("email", "dup@test.com");
            var ex = new ConflictException("DUPLICATE_EMAIL", "Email conflict", details);

            assertThat(ex.getDetails()).containsEntry("email", "dup@test.com");
        }
    }

    // =========================================================
    // InternalServerException (500)
    // =========================================================
    @Nested
    @DisplayName("InternalServerException (500)")
    class InternalServerTests {

        @Test
        @DisplayName("should carry code, message, and HTTP 500")
        void basicFields() {
            var ex = new InternalServerException("INTERNAL_ERROR", "Something went wrong");

            assertThat(ex.getCode()).isEqualTo("INTERNAL_ERROR");
            assertThat(ex.getMessage()).isEqualTo("Something went wrong");
            assertThat(ex.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(ex.getDetails()).isEmpty();
        }

        @Test
        @DisplayName("should include extra details map when provided")
        void withDetails() {
            Map<String, Object> details = Map.of("cause", "DB timeout");
            var ex = new InternalServerException("DB_ERROR", "DB failure", details);

            assertThat(ex.getDetails()).containsEntry("cause", "DB timeout");
        }
    }

    // =========================================================
    // Edge cases applicable to all subclasses
    // =========================================================
    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("null details map should fallback to empty map")
        void nullDetailsFallback() {
            // Using the constructor that accepts details with null
            var ex = new BadRequestException("CODE", "msg", null);
            assertThat(ex.getDetails()).isNotNull().isEmpty();
        }

        @Test
        @DisplayName("empty message is allowed")
        void emptyMessage() {
            var ex = new NotFoundException("CODE", "");
            assertThat(ex.getMessage()).isEmpty();
        }

        @Test
        @DisplayName("exception message is usable in catch blocks")
        void catchBlock() {
            try {
                throw new ConflictException("TEST", "conflict happened");
            } catch (ApiException e) {
                assertThat(e.getCode()).isEqualTo("TEST");
                assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
            }
        }
    }
}
