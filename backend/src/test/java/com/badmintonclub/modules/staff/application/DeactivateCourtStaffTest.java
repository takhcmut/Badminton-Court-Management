package com.badmintonclub.modules.staff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

@ExtendWith(MockitoExtension.class)
class DeactivateCourtStaffTest {

    @Mock
    private CourtStaffAssignmentRepository assignmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DomainEventBus domainEventBus;

    @InjectMocks
    private DeactivateCourtStaff deactivateCourtStaff;

    private UUID assignmentId;
    private UUID actorId;
    private CourtStaffAssignmentEntity assignment;

    @BeforeEach
    void setUp() {
        assignmentId = UUID.randomUUID();
        actorId = UUID.randomUUID();

        Court court = new Court();
        court.setId(UUID.randomUUID());

        UserEntity user = UserEntity.builder().id(UUID.randomUUID()).email("staff@example.com").passwordHash("x").build();

        assignment = CourtStaffAssignmentEntity.builder()
                .id(assignmentId)
                .court(court)
                .user(user)
                .isActive(true)
                .build();
    }

    @Test
    void execute_DeactivatesAndPublishesEvent() {
        UserEntity actor = UserEntity.builder().id(actorId).email("owner@example.com").passwordHash("x").build();

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));

        deactivateCourtStaff.execute(assignmentId, actorId, "off duty");

        assertThat(assignment.getIsActive()).isFalse();
        assertThat(assignment.getDeactivatedBy().getId()).isEqualTo(actorId);
        assertThat(assignment.getNote()).isEqualTo("off duty");

        verify(assignmentRepository, times(1)).save(assignment);
        verify(domainEventBus, times(1)).publish(any());
    }

    @Test
    void execute_MissingAssignment_ThrowsNotFound() {
        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> deactivateCourtStaff.execute(assignmentId, actorId, "off duty"))
                .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("Staff assignment does not exist");

        verify(assignmentRepository, never()).save(any());
        verify(domainEventBus, never()).publish(any());
    }
}
