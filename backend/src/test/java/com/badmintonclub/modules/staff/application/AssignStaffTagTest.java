package com.badmintonclub.modules.staff.application;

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
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffAssignmentTagEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.entity.CourtStaffTagEntity;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentTagRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffTagRepository;

@ExtendWith(MockitoExtension.class)
class AssignStaffTagTest {

    @Mock
    private CourtStaffAssignmentRepository assignmentRepository;

    @Mock
    private CourtStaffTagRepository tagRepository;

    @Mock
    private CourtStaffAssignmentTagRepository assignmentTagRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DomainEventBus domainEventBus;

    @InjectMocks
    private AssignStaffTag assignStaffTag;

    private UUID assignmentId;
    private UUID tagId;
    private UUID actorId;
    private CourtStaffAssignmentEntity assignment;
    private CourtStaffTagEntity tag;

    @BeforeEach
    void setUp() {
        assignmentId = UUID.randomUUID();
        tagId = UUID.randomUUID();
        actorId = UUID.randomUUID();

        Court court = new Court();
        court.setId(UUID.randomUUID());

        UserEntity assignedUser = UserEntity.builder()
                .id(UUID.randomUUID())
                .email("staff@example.com")
                .passwordHash("x")
                .build();

        assignment = CourtStaffAssignmentEntity.builder()
                .id(assignmentId)
                .court(court)
                .user(assignedUser)
                .isActive(true)
                .build();

        tag = CourtStaffTagEntity.builder()
                .id(tagId)
                .court(court)
                .code("CHECKIN")
                .name("Check In")
                .isActive(true)
                .build();
    }

    @Test
    void execute_AssignsTagAndPublishesEvent() {
        UserEntity actor = UserEntity.builder()
                .id(actorId)
                .email("owner@example.com")
                .passwordHash("x")
                .build();

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
        when(tagRepository.findById(tagId)).thenReturn(Optional.of(tag));
        when(assignmentTagRepository.existsByAssignmentAndTag(assignment, tag)).thenReturn(false);
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));

        assignStaffTag.execute(assignmentId, tagId, actorId);

        verify(assignmentTagRepository, times(1)).save(any(CourtStaffAssignmentTagEntity.class));
        verify(domainEventBus, times(1)).publish(any());
    }

    @Test
    void execute_ThrowsConflict_WhenAssignmentInactive() {
        assignment.setIsActive(false);

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
        when(tagRepository.findById(tagId)).thenReturn(Optional.of(tag));

        assertThatThrownBy(() -> assignStaffTag.execute(assignmentId, tagId, actorId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("inactive staff assignment");

        verify(assignmentTagRepository, never()).save(any());
        verify(domainEventBus, never()).publish(any());
    }

    @Test
    void execute_ThrowsConflict_WhenAssignmentAndTagBelongToDifferentCourts() {
        Court otherCourt = new Court();
        otherCourt.setId(UUID.randomUUID());
        tag.setCourt(otherCourt);

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
        when(tagRepository.findById(tagId)).thenReturn(Optional.of(tag));

        assertThatThrownBy(() -> assignStaffTag.execute(assignmentId, tagId, actorId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("same court");

        verify(assignmentTagRepository, never()).save(any());
        verify(domainEventBus, never()).publish(any());
    }

    @Test
    void execute_ThrowsConflict_WhenTagAlreadyAssigned() {
        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
        when(tagRepository.findById(tagId)).thenReturn(Optional.of(tag));
        when(assignmentTagRepository.existsByAssignmentAndTag(assignment, tag)).thenReturn(true);

        assertThatThrownBy(() -> assignStaffTag.execute(assignmentId, tagId, actorId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already assigned");

        verify(assignmentTagRepository, never()).save(any());
        verify(domainEventBus, never()).publish(any());
    }
}
