package com.badmintonclub.modules.court.domain;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.modules.court.application.CourtService;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("CourtService Unit Tests")
class CourtServiceTest {

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private CourtService courtService;

    private Court createSampleCourt() {
        Court court = new Court();
        court.setId(UUID.randomUUID());
        court.setName("Test Court");
        court.setOwnerUserId(UUID.randomUUID());
        court.setHourlyRate(new BigDecimal("100.00"));
        return court;
    }

    // @Test
    // @DisplayName("createCourt should save and return the court")
    // void testCreateCourt() {
    //     Court court = createSampleCourt();
    //     when(courtRepository.save(any(Court.class))).thenReturn(court);

    //     Court created = courtService.createCourt(court);

    //     assertThat(created).isNotNull();
    //     assertThat(created.getName()).isEqualTo("Test Court");
    //     verify(courtRepository).save(court);
    // }

    @Test
    @DisplayName("updateCourt should update if court exists")
    void testUpdateCourt_Success() {
        Court courtToUpdate = createSampleCourt();
        UUID id = courtToUpdate.getId();

        when(courtRepository.findById(id)).thenReturn(Optional.of(courtToUpdate));
        when(courtRepository.save(any(Court.class))).thenReturn(courtToUpdate);

        Court result = courtService.updateCourt(courtToUpdate);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(id);
        verify(courtRepository).findById(id);
        verify(courtRepository).save(courtToUpdate);
    }

    @Test
    @DisplayName("updateCourt should throw BadRequestException if court not found")
    void testUpdateCourt_NotFound() {
        Court courtToUpdate = createSampleCourt();
        UUID id = courtToUpdate.getId();

        when(courtRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courtService.updateCourt(courtToUpdate))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Court not found");

        verify(courtRepository).findById(id);
        verify(courtRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteCourt should call repository deleteById")
    void testDeleteCourt() {
        UUID id = UUID.randomUUID();
        
        courtService.deleteCourt(id);

        verify(courtRepository).deleteById(id);
    }
}
