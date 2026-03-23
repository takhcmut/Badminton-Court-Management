package com.badmintonclub.common.request;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court.CourtStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CourtRequest Validation Tests")
class CourtRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    private CourtRequest validRequest() {
        CourtRequest request = new CourtRequest();
        request.setOwnerUserId(UUID.randomUUID());
        request.setName("Badminton Court Standard");
        request.setAddressLine("123 Sport Street");
        request.setWard("Ward 1");
        request.setDistrict("District 1");
        request.setCity("HN City");
        request.setLatitude(new BigDecimal("21.028511"));
        request.setLongitude(new BigDecimal("105.854167"));
        request.setHourlyRate(new BigDecimal("50000.00"));
        request.setOpenTime(LocalTime.of(6, 0));
        request.setCloseTime(LocalTime.of(22, 0));
        request.setIsPublic(true);
        request.setStatus(CourtStatus.ACTIVE);
        return request;
    }

    @Test
    @DisplayName("Should pass validation with valid request")
    void testValidRequest() {
        CourtRequest request = validRequest();
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Should fail when ownerUserId is null")
    void testOwnerUserIdNull() {
        CourtRequest request = validRequest();
        request.setOwnerUserId(null);

        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations)
            .anyMatch(v -> v.getMessage().equals("Owner user id is required"));
    }

    @Test
    @DisplayName("Should fail when name is blank or too long")
    void testNameValidation() {
        CourtRequest request = validRequest();

        // Blank check
        request.setName("");
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Court name is required"));

        // Length check (> 200 chars)
        request.setName("a".repeat(201));
        violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Court name must be <= 200 characters"));
    }

    @Test
    @DisplayName("Should fail when addressLine is blank or too long")
    void testAddressLineValidation() {
        CourtRequest request = validRequest();

        // Blank check
        request.setAddressLine("");
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Address line is required"));

        // Length check (> 255 chars)
        request.setAddressLine("a".repeat(256));
        violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Address line must be <= 255 characters"));
    }

    @Test
    @DisplayName("Should fail when location fields exceed length limits")
    void testLocationFieldsLength() {
        CourtRequest request = validRequest();
        String longString = "a".repeat(121);

        request.setWard(longString);
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Ward must be <= 120 characters"));

        request.setWard("Valid Ward"); // Reset

        request.setDistrict(longString);
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("District must be <= 120 characters"));

        request.setDistrict("Valid District"); // Reset

        request.setCity(longString);
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("City must be <= 120 characters"));
    }

    @Test
    @DisplayName("Should validate latitude constraints")
    void testLatitudeValidation() {
        CourtRequest request = validRequest();

        // Too low < -90
        request.setLatitude(new BigDecimal("-90.1"));
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Latitude must be >= -90"));

        // Too high > 90
        request.setLatitude(new BigDecimal("90.1"));
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Latitude must be <= 90"));

        // Invalid format (integer > 3 digits)
        request.setLatitude(new BigDecimal("1000.1234567"));
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Latitude format invalid"));
    }

    @Test
    @DisplayName("Should validate longitude constraints")
    void testLongitudeValidation() {
        CourtRequest request = validRequest();

        // Too low < -180
        request.setLongitude(new BigDecimal("-180.1"));
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Longitude must be >= -180"));

        // Too high > 180
        request.setLongitude(new BigDecimal("180.1"));
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Longitude must be <= 180"));

        // Invalid format (integer > 3 digits)
        request.setLongitude(new BigDecimal("1000.1234567"));
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Longitude format invalid"));
    }

    @Test
    @DisplayName("Should validate hourlyRate constraints")
    void testHourlyRateValidation() {
        CourtRequest request = validRequest();

        // Null check
        request.setHourlyRate(null);
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Hourly rate is required"));

        // Negative check
        request.setHourlyRate(new BigDecimal("-1.00"));
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Hourly rate must be >= 0"));

        // Invalid format (fraction > 2 digits)
        // Note: BigDecimal("50.001") might pass if validator rounds, but usually causes violation with @Digits(fraction=2)
        request.setHourlyRate(new BigDecimal("50.001"));
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Hourly rate format invalid"));
    }

    @Test
    @DisplayName("Should fail when mandatory boolean/enum fields are null")
    void testMandatoryEnumsAndBooleans() {
        CourtRequest request = validRequest();

        request.setIsPublic(null);
        Set<ConstraintViolation<CourtRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("isPublic flag is required"));

        request.setIsPublic(true); // Reset

        request.setStatus(null);
        violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().equals("Status is required"));
    }
}
