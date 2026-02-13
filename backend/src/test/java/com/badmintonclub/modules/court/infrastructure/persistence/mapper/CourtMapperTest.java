package com.badmintonclub.modules.court.infrastructure.persistence.mapper;

import com.badmintonclub.common.request.CourtRequest;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CourtMapper Unit Tests")
class CourtMapperTest {

    @Test
    @DisplayName("toEntity should map CourtRequest to Court correctly")
    void testToEntity() {
        // Arrange
        CourtRequest request = new CourtRequest();
        UUID ownerId = UUID.randomUUID();
        request.setOwnerUserId(ownerId);
        request.setName("Mapper Court");
        request.setAddressLine("123 Mapper St");
        request.setWard("Map Ward");
        request.setDistrict("Map District");
        request.setCity("Map City");
        request.setLatitude(new BigDecimal("10.5"));
        request.setLongitude(new BigDecimal("106.5"));
        request.setHourlyRate(new BigDecimal("200000"));
        request.setIsPublic(true);

        // Act
        Court entity = CourtMapper.toEntity(request);

        // Assert
        assertThat(entity.getOwnerUserId()).isEqualTo(ownerId);
        assertThat(entity.getName()).isEqualTo("Mapper Court");
        assertThat(entity.getAddressLine()).isEqualTo("123 Mapper St");
        assertThat(entity.getWard()).isEqualTo("Map Ward");
        assertThat(entity.getDistrict()).isEqualTo("Map District");
        assertThat(entity.getCity()).isEqualTo("Map City");
        assertThat(entity.getLatitude()).isEqualTo(new BigDecimal("10.5"));
        assertThat(entity.getLongitude()).isEqualTo(new BigDecimal("106.5"));
        assertThat(entity.getHourlyRate()).isEqualTo(new BigDecimal("200000"));
        assertThat(entity.getIsPublic()).isTrue();
    }

    @Test
    @DisplayName("toResponse should map Court entity to CourtResponse correctly")
    void testToResponse() {
        // Arrange
        Court court = new Court();
        UUID id = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        court.setId(id);
        court.setOwnerUserId(ownerId);
        court.setName("Response Court");
        court.setAddressLine("456 Response St");
        
        // Act
        CourtResponse response = CourtMapper.toResponse(court);

        // Assert
        assertThat(response.getId()).isEqualTo(id);
        assertThat(response.getOwnerUserId()).isEqualTo(ownerId);
        assertThat(response.getName()).isEqualTo("Response Court");
        assertThat(response.getAddressLine()).isEqualTo("456 Response St");
    }
}
