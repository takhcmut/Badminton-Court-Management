package com.badmintonclub.common.rule;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link ValidationResult} and {@link ValidationError}.
 *
 * Covers:
 *  1. ok() factory → isOk true, error null
 *  2. fail() factory → isOk false, error with code + message
 *  3. ValidationError record fields
 *  4. ok() returns same singleton instance
 */
@DisplayName("ValidationResult & ValidationError")
class ValidationResultTest {

    // =========================================================
    // ValidationResult.ok()
    // =========================================================
    @Nested
    @DisplayName("ok()")
    class OkResult {

        @Test
        @DisplayName("isOk should return true")
        void isOk() {
            var result = ValidationResult.ok();
            assertThat(result.isOk()).isTrue();
        }

        @Test
        @DisplayName("error should be null")
        void errorIsNull() {
            var result = ValidationResult.ok();
            assertThat(result.error()).isNull();
        }

        @Test
        @DisplayName("ok() should return the same singleton instance")
        void singleton() {
            var r1 = ValidationResult.ok();
            var r2 = ValidationResult.ok();
            assertThat(r1).isSameAs(r2);
        }
    }

    // =========================================================
    // ValidationResult.fail()
    // =========================================================
    @Nested
    @DisplayName("fail()")
    class FailResult {

        @Test
        @DisplayName("isOk should return false")
        void isNotOk() {
            var result = ValidationResult.fail("ERR_CODE", "Something went wrong");
            assertThat(result.isOk()).isFalse();
        }

        @Test
        @DisplayName("error should contain the provided code and message")
        void errorFields() {
            var result = ValidationResult.fail("COURT_UNAVAILABLE", "Court is under maintenance");
            assertThat(result.error()).isNotNull();
            assertThat(result.error().code()).isEqualTo("COURT_UNAVAILABLE");
            assertThat(result.error().message()).isEqualTo("Court is under maintenance");
        }

        @Test
        @DisplayName("each fail() call should return a new instance")
        void newInstance() {
            var r1 = ValidationResult.fail("A", "a");
            var r2 = ValidationResult.fail("A", "a");
            assertThat(r1).isNotSameAs(r2);
        }
    }

    // =========================================================
    // ValidationError record
    // =========================================================
    @Nested
    @DisplayName("ValidationError record")
    class ErrorRecord {

        @Test
        @DisplayName("should hold code and message correctly")
        void fields() {
            var error = new ValidationError("BOOKING_CONFLICT", "Time slot already booked");
            assertThat(error.code()).isEqualTo("BOOKING_CONFLICT");
            assertThat(error.message()).isEqualTo("Time slot already booked");
        }

        @Test
        @DisplayName("records with same values should be equal")
        void equality() {
            var e1 = new ValidationError("CODE", "msg");
            var e2 = new ValidationError("CODE", "msg");
            assertThat(e1).isEqualTo(e2);
            assertThat(e1.hashCode()).isEqualTo(e2.hashCode());
        }

        @Test
        @DisplayName("records with different values should not be equal")
        void inequality() {
            var e1 = new ValidationError("CODE_A", "msg");
            var e2 = new ValidationError("CODE_B", "msg");
            assertThat(e1).isNotEqualTo(e2);
        }
    }
}
