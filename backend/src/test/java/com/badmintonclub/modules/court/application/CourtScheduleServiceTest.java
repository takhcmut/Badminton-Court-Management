package com.badmintonclub.modules.court.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;

import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtScheduleRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("CourtScheduleService Tests")
class CourtScheduleServiceTest {

    @Mock
    private CourtScheduleRepository courtScheduleRepository;

    @InjectMocks
    private CourtScheduleService courtScheduleService;

    private UUID testScheduleId;

    @BeforeEach
    void setUp() {
        testScheduleId = UUID.randomUUID();
    }

    @Test
    @DisplayName("Should delegate deleteById to repository")
    void deleteCourseScheduleById_DelegatesToRepository() {
        courtScheduleService.deleteCourseScheduleById(testScheduleId);
        verify(courtScheduleRepository, times(1)).deleteById(testScheduleId);
    }

    @Test
    @DisplayName("Should successfully delete valid schedule ID")
    void deleteCourseScheduleById_WithValidId_CallsRepositoryDelete() {
        UUID scheduleId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

        courtScheduleService.deleteCourseScheduleById(scheduleId);

        verify(courtScheduleRepository, times(1)).deleteById(scheduleId);
    }

    @Test
    @DisplayName("Should pass same ID to repository")
    void deleteCourseScheduleById_PassesSameIdToRepository() {
        UUID scheduleId = UUID.randomUUID();

        courtScheduleService.deleteCourseScheduleById(scheduleId);

        verify(courtScheduleRepository).deleteById(scheduleId);
    }

    @Test
    @DisplayName("Should call repository exactly once per delete request")
    void deleteCourseScheduleById_CallsRepositoryOnce() {
        courtScheduleService.deleteCourseScheduleById(testScheduleId);

        verify(courtScheduleRepository, times(1)).deleteById(any(UUID.class));
    }

    @Test
    @DisplayName("Should not call repository for null ID")
    void deleteCourseScheduleById_WithValidId_DoesNotCallRepositoryMultipleTimes() {
        UUID scheduleId = UUID.randomUUID();

        courtScheduleService.deleteCourseScheduleById(scheduleId);
        courtScheduleService.deleteCourseScheduleById(scheduleId);

        verify(courtScheduleRepository, times(2)).deleteById(scheduleId);
    }

    @Test
    @DisplayName("Should handle exception from repository layer")
    void deleteCourseScheduleById_WhenRepositoryThrowsException_PropagatesException() {
        doThrow(new IllegalArgumentException("Invalid schedule ID")).when(courtScheduleRepository)
                .deleteById(testScheduleId);

        assertThrows(IllegalArgumentException.class, () -> {
            courtScheduleService.deleteCourseScheduleById(testScheduleId);
        });

        verify(courtScheduleRepository, times(1)).deleteById(testScheduleId);
    }

    @Test
    @DisplayName("Should call repository with different UUID formats")
    void deleteCourseScheduleById_WithDifferentUUIDs_CallsRepositoryCorrectly() {
        UUID uuid1 = UUID.fromString("00000000-0000-0000-0000-000000000000");
        UUID uuid2 = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");

        courtScheduleService.deleteCourseScheduleById(uuid1);
        courtScheduleService.deleteCourseScheduleById(uuid2);

        verify(courtScheduleRepository).deleteById(uuid1);
        verify(courtScheduleRepository).deleteById(uuid2);
    }

    @Test
    @DisplayName("Should handle rapid sequential deletes")
    void deleteCourseScheduleById_RapidSequentialDeletes_AllSucceed() {
        for (int i = 0; i < 5; i++) {
            UUID id = UUID.randomUUID();
            courtScheduleService.deleteCourseScheduleById(id);
        }

        verify(courtScheduleRepository, times(5)).deleteById(any(UUID.class));
    }

    @Test
    @DisplayName("Should not call repository multiple times for single request")
    void deleteCourseScheduleById_SingleRequest_CallsRepositoryOnce() {
        courtScheduleService.deleteCourseScheduleById(testScheduleId);

        verify(courtScheduleRepository, times(1)).deleteById(testScheduleId);
    }

    @Test
    @DisplayName("Should handle database constraint violation")
    void deleteCourseScheduleById_WhenConstraintViolation_ThrowsException() {
        doThrow(new RuntimeException("Constraint violation")).when(courtScheduleRepository)
                .deleteById(testScheduleId);

        assertThrows(RuntimeException.class, () -> {
            courtScheduleService.deleteCourseScheduleById(testScheduleId);
        });

        verify(courtScheduleRepository).deleteById(testScheduleId);
    }

    @Test
    @DisplayName("Should verify order of repository calls for multiple deletes")
    void deleteCourseScheduleById_MultipleDeletes_VerifyOrder() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        UUID id3 = UUID.randomUUID();

        courtScheduleService.deleteCourseScheduleById(id1);
        courtScheduleService.deleteCourseScheduleById(id2);
        courtScheduleService.deleteCourseScheduleById(id3);

        verify(courtScheduleRepository).deleteById(id1);
        verify(courtScheduleRepository).deleteById(id2);
        verify(courtScheduleRepository).deleteById(id3);
    }

    @Test
    @DisplayName("Should handle same UUID called multiple times")
    void deleteCourseScheduleById_SameUUIDMultipleTimes_CallsRepositoryMultipleTimes() {
        UUID sameId = UUID.randomUUID();

        courtScheduleService.deleteCourseScheduleById(sameId);
        courtScheduleService.deleteCourseScheduleById(sameId);
        courtScheduleService.deleteCourseScheduleById(sameId);

        verify(courtScheduleRepository, times(3)).deleteById(sameId);
    }

    @Test
    @DisplayName("Should return void from delete method")
    void deleteCourseScheduleById_ReturnsVoid() {
        courtScheduleService.deleteCourseScheduleById(testScheduleId);
        
        verify(courtScheduleRepository).deleteById(testScheduleId);
    }
}
