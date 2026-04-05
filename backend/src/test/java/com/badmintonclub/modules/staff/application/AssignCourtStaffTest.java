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
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.request.staff.AssignCourtStaffRequest;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

@ExtendWith(MockitoExtension.class)
class AssignCourtStaffTest {

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourtStaffAssignmentRepository assignmentRepository;

    @Mock
    private DomainEventBus domainEventBus;

    @InjectMocks
    private AssignCourtStaff assignCourtStaff;

    private UUID courtId;
    private UUID userId;
    private UUID actorId;
    private Court court;
    private UserEntity user;
    private UserEntity actor;

    @BeforeEach
    void setUp() {
        courtId = UUID.randomUUID();
        userId = UUID.randomUUID();
        actorId = UUID.randomUUID();

        court = new Court();
        court.setId(courtId);

        user = UserEntity.builder().id(userId).email("staff@example.com").passwordHash("x").build();
        actor = UserEntity.builder().id(actorId).email("owner@example.com").passwordHash("x").build();
    }

    @Test
    void execute_NewAssignment_SavesAndPublishesEvent() {
        AssignCourtStaffRequest req = new AssignCourtStaffRequest();
        req.setUserId(userId);
        req.setActorId(actorId);
        req.setNote("new assign");

        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));
        when(assignmentRepository.findByUser_IdAndIsActiveTrue(userId)).thenReturn(Optional.empty());
        when(assignmentRepository.findByCourt_IdAndUser_Id(courtId, userId)).thenReturn(Optional.empty());
        when(assignmentRepository.save(any(CourtStaffAssignmentEntity.class))).thenAnswer(inv -> {
            CourtStaffAssignmentEntity saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        CourtStaffAssignmentEntity saved = assignCourtStaff.execute(courtId, actorId, req);

        assertThat(saved.getIsActive()).isTrue();
        assertThat(saved.getCourt().getId()).isEqualTo(courtId);
        assertThat(saved.getUser().getId()).isEqualTo(userId);
        verify(assignmentRepository, times(1)).save(any(CourtStaffAssignmentEntity.class));
        verify(domainEventBus, times(1)).publish(any());
    }

    @Test
    void execute_AlreadyActiveAssignment_ThrowsConflict() {
        AssignCourtStaffRequest req = new AssignCourtStaffRequest();
        req.setUserId(userId);
        req.setActorId(actorId);

        CourtStaffAssignmentEntity existing = CourtStaffAssignmentEntity.builder()
                .id(UUID.randomUUID())
                .court(court)
                .user(user)
                .isActive(true)
                .build();

        when(courtRepository.findById(courtId)).thenReturn(Optional.of(court));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));
        when(assignmentRepository.findByUser_IdAndIsActiveTrue(userId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> assignCourtStaff.execute(courtId, actorId, req))
                .isInstanceOf(ConflictException.class)
            .hasMessageContaining("already active staff");

        verify(assignmentRepository, never()).save(any());
        verify(domainEventBus, never()).publish(any());
    }
}
