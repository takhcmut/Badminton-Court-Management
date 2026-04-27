package com.badmintonclub.modules.court.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link Court} entity.
 * 
 * Tests entity construction, default values, and lifecycle callbacks
 * WITHOUT requiring JPA context (pure unit tests).
 */
@DisplayName("Court Entity Unit Tests")
class CourtEntityTest {

    private Court court;
    private UUID testOwnerId;

    @BeforeEach
    void setUp() {
        testOwnerId = UUID.randomUUID();
        court = new Court();
    }

    // =========================================================
    // Default Values Tests
    // =========================================================
    @Nested
    @DisplayName("Default Values")
    class DefaultValuesTests {

        @Test
        @DisplayName("hourlyRate should default to BigDecimal.ZERO")
        void hourlyRate_DefaultsToZero() {
            assertThat(court.getHourlyRate()).isEqualTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("amenities should default to empty HashMap")
        void amenities_DefaultsToEmptyMap() {
            assertThat(court.getAmenities()).isNotNull();
            assertThat(court.getAmenities()).isEmpty();
            assertThat(court.getAmenities()).isInstanceOf(HashMap.class);
        }

        @Test
        @DisplayName("isPublic should default to true")
        void isPublic_DefaultsToTrue() {
            assertThat(court.getIsPublic()).isTrue();
        }

        @Test
        @DisplayName("status should default to ACTIVE")
        void status_DefaultsToActive() {
            assertThat(court.getStatus()).isEqualTo(Court.CourtStatus.ACTIVE);
        }
    }

    // =========================================================
    // Setter/Getter Tests
    // =========================================================
    @Nested
    @DisplayName("Setters and Getters")
    class SetterGetterTests {

        @Test
        @DisplayName("should set and get ownerUserId correctly")
        void ownerUserId_SetAndGet() {
            court.setOwnerUserId(testOwnerId);
            assertThat(court.getOwnerUserId()).isEqualTo(testOwnerId);
        }

        @Test
        @DisplayName("should set and get name correctly")
        void name_SetAndGet() {
            court.setName("Test Badminton Court");
            assertThat(court.getName()).isEqualTo("Test Badminton Court");
        }

        @Test
        @DisplayName("should set and get addressLine correctly")
        void addressLine_SetAndGet() {
            court.setAddressLine("123 Main Street");
            assertThat(court.getAddressLine()).isEqualTo("123 Main Street");
        }

        @Test
        @DisplayName("should set and get location fields correctly")
        void locationFields_SetAndGet() {
            court.setWard("Ward 1");
            court.setDistrict("District 7");
            court.setCity("Ho Chi Minh City");
            court.setLatitude(new BigDecimal("10.7654321"));
            court.setLongitude(new BigDecimal("106.1234567"));

            assertThat(court.getWard()).isEqualTo("Ward 1");
            assertThat(court.getDistrict()).isEqualTo("District 7");
            assertThat(court.getCity()).isEqualTo("Ho Chi Minh City");
            assertThat(court.getLatitude()).isEqualByComparingTo("10.7654321");
            assertThat(court.getLongitude()).isEqualByComparingTo("106.1234567");
        }

        @Test
        @DisplayName("should set and get hourlyRate correctly")
        void hourlyRate_SetAndGet() {
            BigDecimal rate = new BigDecimal("150000.50");
            court.setHourlyRate(rate);
            assertThat(court.getHourlyRate()).isEqualByComparingTo(rate);
        }

        @Test
        @DisplayName("should set and get amenities correctly")
        void amenities_SetAndGet() {
            Map<String, Object> amenities = new HashMap<>();
            amenities.put("parking", true);
            amenities.put("showers", 4);
            amenities.put("equipment", "rackets");

            court.setAmenities(amenities);

            assertThat(court.getAmenities()).hasSize(3);
            assertThat(court.getAmenities()).containsEntry("parking", true);
            assertThat(court.getAmenities()).containsEntry("showers", 4);
            assertThat(court.getAmenities()).containsEntry("equipment", "rackets");
        }

        @Test
        @DisplayName("should set and get isPublic correctly")
        void isPublic_SetAndGet() {
            court.setIsPublic(false);
            assertThat(court.getIsPublic()).isFalse();

            court.setIsPublic(true);
            assertThat(court.getIsPublic()).isTrue();
        }

        @Test
        @DisplayName("should set and get status correctly for all enum values")
        void status_SetAndGet_AllValues() {
            for (Court.CourtStatus status : Court.CourtStatus.values()) {
                court.setStatus(status);
                assertThat(court.getStatus()).isEqualTo(status);
            }
        }
    }

    // =========================================================
    // Lifecycle Callback Tests
    // =========================================================
    @Nested
    @DisplayName("Lifecycle Callbacks")
    class LifecycleCallbackTests {

        @Test
        @DisplayName("prePersist should set createdAt and updatedAt to current time")
        void prePersist_SetsTimestamps() {
            assertThat(court.getCreatedAt()).isNull();
            assertThat(court.getUpdatedAt()).isNull();

            court.prePersist();

            assertThat(court.getCreatedAt()).isNotNull();
            assertThat(court.getUpdatedAt()).isNotNull();
            assertThat(court.getCreatedAt()).isEqualTo(court.getUpdatedAt());
        }

        @Test
        @DisplayName("preUpdate should update only updatedAt")
        void preUpdate_UpdatesOnlyUpdatedAt() {
            court.prePersist(); // First, simulate persist
            var originalCreatedAt = court.getCreatedAt();
            var originalUpdatedAt = court.getUpdatedAt();

            // Small delay to ensure different timestamp
            try { Thread.sleep(10); } catch (InterruptedException ignored) {}

            court.preUpdate();

            assertThat(court.getCreatedAt()).isEqualTo(originalCreatedAt);
            assertThat(court.getUpdatedAt()).isAfterOrEqualTo(originalUpdatedAt);
        }
    }

    // =========================================================
    // Constructor Tests
    // =========================================================
    @Nested
    @DisplayName("All Args Constructor")
    class AllArgsConstructorTests {

        @Test
        @DisplayName("should create Court with all fields populated")
        void allArgsConstructor_CreatesFullyPopulatedCourt() {
            UUID id = UUID.randomUUID();
            Map<String, Object> amenities = Map.of("parking", true);

            Court fullCourt = new Court(
                id,
                testOwnerId,
                "Full Court",
                "456 Full Street",
                "Ward 2",
                null,
                "District 3",
                null,
                "Hanoi",
                null,
                new BigDecimal("21.0285"),
                new BigDecimal("105.8542"),
                new BigDecimal("200000.00"),
                new HashMap<>(amenities),
                false,
                Court.CourtStatus.MAINTENANCE,
                null, // createdAt
                null, // updatedAt
                null, // deletedAt
                null, // courtPhotos
                null, // photos (transient)
                null, // schedule (transient)
                null  // pricingRules (transient)
            );

            assertThat(fullCourt.getId()).isEqualTo(id);
            assertThat(fullCourt.getOwnerUserId()).isEqualTo(testOwnerId);
            assertThat(fullCourt.getName()).isEqualTo("Full Court");
            assertThat(fullCourt.getAddressLine()).isEqualTo("456 Full Street");
            assertThat(fullCourt.getWard()).isEqualTo("Ward 2");
            assertThat(fullCourt.getDistrict()).isEqualTo("District 3");
            assertThat(fullCourt.getCity()).isEqualTo("Hanoi");
            assertThat(fullCourt.getLatitude()).isEqualByComparingTo("21.0285");
            assertThat(fullCourt.getLongitude()).isEqualByComparingTo("105.8542");
            assertThat(fullCourt.getHourlyRate()).isEqualByComparingTo("200000.00");
            assertThat(fullCourt.getAmenities()).containsEntry("parking", true);
            assertThat(fullCourt.getIsPublic()).isFalse();
            assertThat(fullCourt.getStatus()).isEqualTo(Court.CourtStatus.MAINTENANCE);
        }
    }

    // =========================================================
    // CourtStatus Enum Tests
    // =========================================================
    @Nested
    @DisplayName("CourtStatus Enum")
    class CourtStatusTests {

        @Test
        @DisplayName("should have exactly 3 status values")
        void courtStatus_HasThreeValues() {
            assertThat(Court.CourtStatus.values()).hasSize(3);
        }

        @Test
        @DisplayName("status values should be ACTIVE, INACTIVE, MAINTENANCE")
        void courtStatus_ContainsExpectedValues() {
            assertThat(Court.CourtStatus.values())
                .containsExactly(
                    Court.CourtStatus.ACTIVE,
                    Court.CourtStatus.INACTIVE,
                    Court.CourtStatus.MAINTENANCE
                );
        }

        @Test
        @DisplayName("valueOf should parse status strings correctly")
        void courtStatus_ValueOfWorks() {
            assertThat(Court.CourtStatus.valueOf("ACTIVE")).isEqualTo(Court.CourtStatus.ACTIVE);
            assertThat(Court.CourtStatus.valueOf("INACTIVE")).isEqualTo(Court.CourtStatus.INACTIVE);
            assertThat(Court.CourtStatus.valueOf("MAINTENANCE")).isEqualTo(Court.CourtStatus.MAINTENANCE);
        }
    }
}
