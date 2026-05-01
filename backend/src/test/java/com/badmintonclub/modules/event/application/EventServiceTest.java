package com.badmintonclub.modules.event.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.request.event.EventUpsertRequest;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.event.domain.model.EventRegistrationStatus;
import com.badmintonclub.modules.event.domain.model.EventStatus;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventNotificationSubscriptionEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventRegistrationEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventNotificationSubscriptionRepository;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventRegistrationRepository;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventRepository;
import com.badmintonclub.modules.loyalty.application.MembershipService;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.provider.NotificationSender;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private EventRegistrationRepository registrationRepository;

    @Mock
    private EventNotificationSubscriptionRepository notificationSubscriptionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private CourtStaffAssignmentRepository staffAssignmentRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @Mock
    private NotificationSender notificationSender;

    @Mock
    private MembershipService membershipService;

    @InjectMocks
    private EventService eventService;

    @Test
    @DisplayName("cancelling a registration notifies slot subscribers when a full event gains a spot")
    void cancelMyRegistration_NotifiesSlotSubscribersWhenFullEventOpens() {
        UUID eventId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID subscriberId = UUID.randomUUID();
        EventEntity event = event(eventId, 2);
        EventRegistrationEntity registration = EventRegistrationEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .user(UserEntity.builder().id(actorId).build())
                .status(EventRegistrationStatus.REGISTERED)
                .build();
        EventNotificationSubscriptionEntity subscription = EventNotificationSubscriptionEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .user(UserEntity.builder().id(subscriberId).build())
                .slotAvailable(true)
                .subscribed(true)
                .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(actorId);
        when(registrationRepository.findByEvent_IdAndUser_IdAndStatus(
                eventId,
                actorId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(Optional.of(registration), Optional.empty());
        when(registrationRepository.countByEvent_IdAndStatus(eventId, EventRegistrationStatus.REGISTERED))
                .thenReturn(2L, 1L, 1L);
        when(notificationSubscriptionRepository.findByEventIdAndSubscribedTrueAndSlotAvailableTrue(eventId))
                .thenReturn(List.of(subscription));
        when(eventRepository.findDetailById(eventId)).thenReturn(Optional.of(event));
        when(registrationRepository.countCancelledByEventId(eventId)).thenReturn(1L);
        when(registrationRepository.findAllByEvent_IdAndStatusOrderByRegisteredAtAsc(
                eventId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(List.of());

        eventService.cancelMyRegistration(eventId);

        ArgumentCaptor<NotificationMessage> captor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(notificationSender).send(captor.capture());
        NotificationMessage message = captor.getValue();
        assertThat(message.getRecipient()).isEqualTo(subscriberId.toString());
        assertThat(message.getType()).isEqualTo("event");
        assertThat(message.getSourceEventType()).isEqualTo("EVENT_SLOT_AVAILABLE");
        assertThat(message.getActionUrl()).isEqualTo("/events/" + eventId);
        verify(registrationRepository).save(registration);
        assertThat(registration.getStatus()).isEqualTo(EventRegistrationStatus.CANCELLED);
    }

    @Test
    @DisplayName("checking in participant for an already ended club event grants event check-in XP through idempotent ledger")
    void checkInParticipant_GrantsEventCheckinXp() {
        UUID eventId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID registrationId = UUID.randomUUID();
        EventEntity event = event(eventId, 4);
        event.setOrganizerType("CLUB");
        OffsetDateTime endedStart = OffsetDateTime.now().minusHours(3);
        event.setStartDatetime(endedStart);
        event.setEndDatetime(endedStart.plusHours(2));
        event.setStatus(EventStatus.COMPLETED);
        event.setOrganizer(UserEntity.builder().id(managerId).build());
        EventRegistrationEntity registration = EventRegistrationEntity.builder()
                .id(registrationId)
                .event(event)
                .user(UserEntity.builder().id(participantId).email("player@example.com").build())
                .status(EventRegistrationStatus.REGISTERED)
                .registeredAt(OffsetDateTime.now().minusHours(1))
                .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(managerId);
        when(eventRepository.findDetailById(eventId)).thenReturn(Optional.of(event));
        when(registrationRepository.findById(registrationId)).thenReturn(Optional.of(registration));
        when(registrationRepository.countByEvent_IdAndStatus(eventId, EventRegistrationStatus.REGISTERED))
                .thenReturn(1L);
        when(registrationRepository.countCancelledByEventId(eventId)).thenReturn(0L);
        when(registrationRepository.findByEvent_IdAndUser_IdAndStatus(
                eventId,
                managerId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(Optional.empty());
        when(registrationRepository.findAllByEvent_IdAndStatusOrderByRegisteredAtAsc(
                eventId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(List.of(registration));

        eventService.checkInParticipant(eventId, registrationId);

        assertThat(registration.getCheckedInAt()).isNotNull();
        assertThat(registration.getCheckedInBy()).isEqualTo(managerId);
        verify(membershipService).recordXpIfAbsent(
                participantId,
                "event_checkin",
                35,
                "Joined club event and checked in successfully",
                "event",
                eventId
        );
    }

    @Test
    @DisplayName("joining a club event without check-in does not grant event check-in XP")
    void join_DoesNotGrantEventCheckinXpBeforeCheckIn() {
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        EventEntity event = event(eventId, 4);
        event.setOrganizerType("CLUB");

        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(eventRepository.findDetailById(eventId)).thenReturn(Optional.of(event));
        when(registrationRepository.countByEvent_IdAndStatus(eventId, EventRegistrationStatus.REGISTERED))
                .thenReturn(0L);
        when(registrationRepository.findByEvent_IdAndUser_IdAndStatus(
                eventId,
                userId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(Optional.empty());
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(registrationRepository.countCancelledByEventId(eventId)).thenReturn(0L);
        when(registrationRepository.findAllByEvent_IdAndStatusOrderByRegisteredAtAsc(
                eventId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(List.of());

        eventService.join(eventId);

        verify(registrationRepository).save(any(EventRegistrationEntity.class));
        verify(membershipService, never()).recordXpIfAbsent(any(), any(), anyInt(), any(), any(), any());
    }

    @Test
    @DisplayName("checking in participant for a non-club event does not grant club event XP")
    void checkInParticipant_DoesNotGrantXpForNonClubEvent() {
        UUID eventId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID registrationId = UUID.randomUUID();
        EventEntity event = event(eventId, 4);
        event.setOrganizerType("COURT");
        event.setOrganizer(UserEntity.builder().id(managerId).build());
        EventRegistrationEntity registration = EventRegistrationEntity.builder()
                .id(registrationId)
                .event(event)
                .user(UserEntity.builder().id(participantId).email("player@example.com").build())
                .status(EventRegistrationStatus.REGISTERED)
                .registeredAt(OffsetDateTime.now().minusHours(1))
                .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(managerId);
        when(eventRepository.findDetailById(eventId)).thenReturn(Optional.of(event));
        when(registrationRepository.findById(registrationId)).thenReturn(Optional.of(registration));
        when(registrationRepository.countByEvent_IdAndStatus(eventId, EventRegistrationStatus.REGISTERED))
                .thenReturn(1L);
        when(registrationRepository.countCancelledByEventId(eventId)).thenReturn(0L);
        when(registrationRepository.findByEvent_IdAndUser_IdAndStatus(
                eventId,
                managerId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(Optional.empty());
        when(registrationRepository.findAllByEvent_IdAndStatusOrderByRegisteredAtAsc(
                eventId,
                EventRegistrationStatus.REGISTERED
        )).thenReturn(List.of(registration));

        eventService.checkInParticipant(eventId, registrationId);

        assertThat(registration.getCheckedInAt()).isNotNull();
        verify(membershipService, never()).recordXpIfAbsent(any(), any(), anyInt(), any(), any(), any());
    }

    @Test
    @DisplayName("create rejects unsupported event dates before persistence")
    void create_RejectsUnsupportedPastEventDate() {
        UUID userId = UUID.randomUUID();
        EventUpsertRequest request = new EventUpsertRequest();
        request.setTitle("Ancient event");
        request.setDescription("Invalid date");
        request.setEventType("SOCIAL");
        request.setOrganizerType("USER");
        request.setLocation("District 1");
        request.setStartDatetime(OffsetDateTime.parse("0005-01-01T09:00:00+07:00"));
        request.setEndDatetime(OffsetDateTime.parse("0005-01-01T10:00:00+07:00"));
        request.setRegistrationDeadline(OffsetDateTime.parse("0005-01-01T08:00:00+07:00"));
        request.setCapacity(8);
        request.setVisibility("PUBLIC");

        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(UserEntity.builder().id(userId).email("player@example.com").build()));

        assertThatThrownBy(() -> eventService.create(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("within the next 2 years");
    }

    @Test
    @DisplayName("player can create user-organized event without selecting a managed court")
    void create_UserOrganizerDoesNotRequireManagedCourt() {
        UUID userId = UUID.randomUUID();
        EventUpsertRequest request = new EventUpsertRequest();
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        request.setTitle("Player meetup");
        request.setDescription("Friendly open games");
        request.setEventType("SOCIAL");
        request.setOrganizerType("USER");
        request.setLocation("District 1 sports hall");
        request.setStartDatetime(start);
        request.setEndDatetime(start.plusHours(2));
        request.setRegistrationDeadline(start.minusHours(2));
        request.setCapacity(8);
        request.setVisibility("PUBLIC");

        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).email("player@example.com").build()));
        when(eventRepository.save(any(EventEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(registrationRepository.countByEvent_IdAndStatus(any(), any())).thenReturn(0L);
        when(registrationRepository.findByEvent_IdAndUser_IdAndStatus(any(), any(), any())).thenReturn(Optional.empty());
        when(registrationRepository.countCancelledByEventId(any())).thenReturn(0L);
        when(registrationRepository.findAllByEvent_IdAndStatusOrderByRegisteredAtAsc(any(), any())).thenReturn(List.of());

        var response = eventService.create(request);

        assertThat(response.getOrganizerType()).isEqualTo("USER");
        assertThat(response.getCourtId()).isNull();
        verify(notificationSubscriptionRepository, never()).save(any(EventNotificationSubscriptionEntity.class));
    }

    private EventEntity event(UUID eventId, int capacity) {
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        return EventEntity.builder()
                .id(eventId)
                .title("Open doubles")
                .description("Friendly doubles session")
                .eventType("TOURNAMENT")
                .organizerType("COURT")
                .organizer(UserEntity.builder().id(UUID.randomUUID()).build())
                .location("Main hall")
                .startDatetime(start)
                .endDatetime(start.plusHours(2))
                .startTime(start)
                .endTime(start.plusHours(2))
                .capacity(capacity)
                .registrationDeadline(start.minusHours(1))
                .visibility("PUBLIC")
                .status(EventStatus.OPEN_REGISTRATION)
                .build();
    }
}
