package com.badmintonclub.modules.event.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.event.EventUpsertRequest;
import com.badmintonclub.common.response.event.EventParticipantResponse;
import com.badmintonclub.common.response.event.EventResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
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

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class EventService {

    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;
    private final EventNotificationSubscriptionRepository notificationSubscriptionRepository;
    private final UserRepository userRepository;
    private final CourtRepository courtRepository;
    private final CourtStaffAssignmentRepository staffAssignmentRepository;
    private final CurrentUserFacade currentUserFacade;
    private final NotificationSender notificationSender;
    private final MembershipService membershipService;

    @Transactional(readOnly = true)
    public List<EventResponse> list(String tab, String keyword) {
        UUID userId = currentUserFacade.getCurrentUserIdOrNull();
        String normalizedTab = normalize(tab, "discover");
        String normalizedKeyword = normalizeKeyword(keyword);
        boolean admin = userId != null && hasRole("ROLE_ADMIN");

        List<EventEntity> events = switch (normalizedTab) {
            case "my" -> userId == null ? List.of() : eventRepository.findMyRegistrations(userId, normalizedKeyword);
            case "managed" -> userId == null ? List.of() : eventRepository.findManagedEvents(userId, admin, normalizedKeyword);
            default -> eventRepository.findDiscoverEvents(
                    normalizedKeyword,
                    EventStatus.OPEN_REGISTRATION,
                    OffsetDateTime.now()
            );
        };

        return events.stream().map(event -> toResponse(event, userId, false)).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse getDetail(UUID eventId) {
        UUID userId = currentUserFacade.getCurrentUserIdOrNull();
        EventEntity event = getEvent(eventId);
        return toResponse(event, userId, true);
    }

    public EventResponse create(EventUpsertRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        UserEntity organizer = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));
        Court court = resolveAllowedCourt(request, userId, true);
        validateRequest(request);

        EventEntity event = EventEntity.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .eventType(normalize(request.getEventType(), "TOURNAMENT").toUpperCase(Locale.ROOT))
                .organizerType(normalize(request.getOrganizerType(), "COURT").toUpperCase(Locale.ROOT))
                .organizer(organizer)
                .createdBy(organizer)
                .court(court)
                .location(request.getLocation().trim())
                .startDatetime(request.getStartDatetime())
                .endDatetime(request.getEndDatetime())
                .startTime(request.getStartDatetime())
                .endTime(request.getEndDatetime())
                .capacity(request.getCapacity())
                .registrationDeadline(request.getRegistrationDeadline())
                .visibility(normalize(request.getVisibility(), "PUBLIC").toUpperCase(Locale.ROOT))
                .rulesNotes(blankToNull(request.getRulesNotes()))
                .status(EventStatus.OPEN_REGISTRATION)
                .build();

        return toResponse(eventRepository.save(event), userId, true);
    }

    public EventResponse update(UUID eventId, EventUpsertRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventEntity event = getEvent(eventId);
        if (!canManage(event, userId)) {
            throw new ForbiddenException("EVENT_FORBIDDEN", "You do not have permission to edit this event");
        }
        Court court = resolveAllowedCourt(request, userId, false);
        validateRequest(request);
        validateCapacityAgainstParticipants(event.getId(), request.getCapacity());

        int previousRegistered = (int) registrationRepository.countByEvent_IdAndStatus(
                event.getId(),
                EventRegistrationStatus.REGISTERED
        );
        int previousSpotsLeft = spotsLeft(event, previousRegistered);

        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription().trim());
        event.setEventType(normalize(request.getEventType(), "TOURNAMENT").toUpperCase(Locale.ROOT));
        event.setOrganizerType(normalize(request.getOrganizerType(), "COURT").toUpperCase(Locale.ROOT));
        event.setCourt(court);
        event.setLocation(request.getLocation().trim());
        event.setStartDatetime(request.getStartDatetime());
        event.setEndDatetime(request.getEndDatetime());
        event.setStartTime(request.getStartDatetime());
        event.setEndTime(request.getEndDatetime());
        event.setCapacity(request.getCapacity());
        event.setRegistrationDeadline(request.getRegistrationDeadline());
        event.setVisibility(normalize(request.getVisibility(), "PUBLIC").toUpperCase(Locale.ROOT));
        event.setRulesNotes(blankToNull(request.getRulesNotes()));

        EventEntity saved = eventRepository.save(event);
        notifyEventChanged(saved, userId);
        notifySlotAvailableIfNeeded(saved, userId, previousSpotsLeft);

        return toResponse(saved, userId, true);
    }

    public EventResponse cancel(UUID eventId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventEntity event = getEvent(eventId);
        if (!canManage(event, userId)) {
            throw new ForbiddenException("EVENT_FORBIDDEN", "You do not have permission to cancel this event");
        }
        event.setStatus(EventStatus.CANCELLED);
        return toResponse(eventRepository.save(event), userId, true);
    }

    public EventResponse join(UUID eventId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventEntity event = getEvent(eventId);
        EventResponse state = toResponse(event, userId, false);
        if (!Boolean.TRUE.equals(state.getCanJoin())) {
            throw new BadRequestException("EVENT_JOIN_UNAVAILABLE", "This event cannot be joined");
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));
        EventRegistrationEntity registration = EventRegistrationEntity.builder()
                .event(event)
                .user(user)
                .status(EventRegistrationStatus.REGISTERED)
                .registeredAt(OffsetDateTime.now())
                .build();
        registrationRepository.save(registration);
        return toResponse(event, userId, true);
    }

    public EventResponse cancelMyRegistration(UUID eventId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventRegistrationEntity registration = registrationRepository
                .findByEvent_IdAndUser_IdAndStatus(eventId, userId, EventRegistrationStatus.REGISTERED)
                .orElseThrow(() -> new NotFoundException("EVENT_REGISTRATION_NOT_FOUND", "Registration was not found"));
        EventEntity event = registration.getEvent();
        int previousRegistered = (int) registrationRepository.countByEvent_IdAndStatus(
                eventId,
                EventRegistrationStatus.REGISTERED
        );
        int previousSpotsLeft = spotsLeft(event, previousRegistered);
        registration.setStatus(EventRegistrationStatus.CANCELLED);
        registration.setCancelledAt(OffsetDateTime.now());
        registrationRepository.save(registration);
        notifySlotAvailableIfNeeded(event, userId, previousSpotsLeft);
        return getDetail(eventId);
    }

    public EventResponse removeParticipant(UUID eventId, UUID registrationId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventEntity event = getEvent(eventId);
        if (!canManage(event, userId)) {
            throw new ForbiddenException("EVENT_FORBIDDEN", "You do not have permission to manage participants");
        }
        EventRegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new NotFoundException("EVENT_REGISTRATION_NOT_FOUND", "Registration was not found"));
        if (!registration.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("EVENT_REGISTRATION_MISMATCH", "Registration does not belong to this event");
        }
        int previousRegistered = (int) registrationRepository.countByEvent_IdAndStatus(
                eventId,
                EventRegistrationStatus.REGISTERED
        );
        int previousSpotsLeft = spotsLeft(event, previousRegistered);
        registration.setStatus(EventRegistrationStatus.CANCELLED);
        registration.setCancelledAt(OffsetDateTime.now());
        registrationRepository.save(registration);
        notifySlotAvailableIfNeeded(event, userId, previousSpotsLeft);
        return toResponse(event, userId, true);
    }

    public EventResponse checkInParticipant(UUID eventId, UUID registrationId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventEntity event = getEvent(eventId);
        if (!canManage(event, userId)) {
            throw new ForbiddenException("EVENT_FORBIDDEN", "You do not have permission to check in participants");
        }
        EventRegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new NotFoundException("EVENT_REGISTRATION_NOT_FOUND", "Registration was not found"));
        if (!registration.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("EVENT_REGISTRATION_MISMATCH", "Registration does not belong to this event");
        }
        if (registration.getStatus() != EventRegistrationStatus.REGISTERED) {
            throw new BadRequestException("EVENT_REGISTRATION_NOT_ACTIVE", "Only registered participants can check in");
        }
        if (registration.getCheckedInAt() == null) {
            registration.setCheckedInAt(OffsetDateTime.now());
            registration.setCheckedInBy(userId);
            registrationRepository.save(registration);
        }
        grantClubEventCheckinXp(registration);
        return toResponse(event, userId, true);
    }

    private void grantClubEventCheckinXp(EventRegistrationEntity registration) {
        EventEntity event = registration.getEvent();
        UserEntity participant = registration.getUser();
        if (event == null
                || participant == null
                || registration.getStatus() != EventRegistrationStatus.REGISTERED
                || registration.getCheckedInAt() == null
                || !"CLUB".equalsIgnoreCase(event.getOrganizerType())) {
            return;
        }
        if (event.getOrganizer() != null && event.getOrganizer().getId().equals(participant.getId())) {
            return;
        }
        membershipService.recordXpIfAbsent(
                participant.getId(),
                "event_checkin",
                35,
                "Joined club event and checked in successfully",
                "event",
                event.getId()
        );
    }

    private EventEntity getEvent(UUID eventId) {
        return eventRepository.findDetailById(eventId)
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Event was not found"));
    }

    private void validateRequest(EventUpsertRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime latestSupportedStart = now.plusYears(2);
        if (request.getStartDatetime().isBefore(now) || request.getStartDatetime().isAfter(latestSupportedStart)) {
            String message = "Event start date must be in the future and within the next 2 years.";
            throw new BadRequestException(
                    "EVENT_START_DATE_UNSUPPORTED",
                    message,
                    Map.of("fieldErrors", List.of(Map.of("field", "startDatetime", "message", message)))
            );
        }
        if (!request.getStartDatetime().isBefore(request.getEndDatetime())) {
            String message = "End date must be after start date.";
            throw new BadRequestException(
                    "EVENT_TIME_INVALID",
                    message,
                    Map.of("fieldErrors", List.of(Map.of("field", "endDatetime", "message", message)))
            );
        }
        if (request.getRegistrationDeadline().isAfter(request.getStartDatetime())) {
            String message = "Registration deadline must be before the event starts.";
            throw new BadRequestException(
                    "EVENT_DEADLINE_INVALID",
                    message,
                    Map.of("fieldErrors", List.of(Map.of("field", "registrationDeadline", "message", message)))
            );
        }
    }

    private void validateCapacityAgainstParticipants(UUID eventId, Integer capacity) {
        long registered = registrationRepository.countByEvent_IdAndStatus(eventId, EventRegistrationStatus.REGISTERED);
        int requestedCapacity = capacity == null ? 0 : capacity;

        if (requestedCapacity < registered) {
            String message = "Capacity cannot be less than current participants.";
            throw new BadRequestException(
                    "EVENT_CAPACITY_BELOW_PARTICIPANTS",
                    message,
                    Map.of(
                            "fieldErrors", List.of(Map.of("field", "capacity", "message", message)),
                            "currentParticipants", registered
                    )
            );
        }
    }

    private Court resolveAllowedCourt(EventUpsertRequest request, UUID userId, boolean requireCreatePermission) {
        UUID courtId = request.getCourtId();
        String organizerType = normalize(request.getOrganizerType(), "COURT").toUpperCase(Locale.ROOT);
        boolean admin = hasRole("ROLE_ADMIN");
        boolean clubManager = hasRole("ROLE_CLUB_LEADER");

        if (courtId == null) {
            if (requireCreatePermission && "USER".equals(organizerType)) {
                return null;
            }
            if (requireCreatePermission && !(admin || clubManager)) {
                throw new ForbiddenException("EVENT_CREATE_FORBIDDEN", "You do not have permission to create events");
            }
            return null;
        }

        Court court = courtRepository.findById(courtId)
                .orElseThrow(() -> new NotFoundException("COURT_NOT_FOUND", "Court was not found"));

        boolean owner = userId.equals(court.getOwnerUserId());
        boolean staff = hasRole("ROLE_STAFF");
        boolean assignedStaff = staffAssignmentRepository.existsByCourt_IdAndUser_IdAndIsActiveTrue(courtId, userId);
        if (!(admin || owner || assignedStaff)) {
            throw new ForbiddenException("COURT_FORBIDDEN", "You do not have permission for this court");
        }
        return court;
    }

    private EventResponse toResponse(EventEntity event, UUID userId, boolean includeParticipants) {
        long registered = registrationRepository.countByEvent_IdAndStatus(event.getId(), EventRegistrationStatus.REGISTERED);
        long cancelled = registrationRepository.countCancelledByEventId(event.getId());
        boolean registeredByMe = userId != null && registrationRepository
                .findByEvent_IdAndUser_IdAndStatus(event.getId(), userId, EventRegistrationStatus.REGISTERED)
                .isPresent();
        boolean owner = userId != null && event.getOrganizer() != null && userId.equals(event.getOrganizer().getId());
        boolean manage = userId != null && canManage(event, userId);
        int spotsLeft = Math.max(0, event.getCapacity() - (int) registered);
        boolean joinable = !registeredByMe
                && spotsLeft > 0
                && event.getStatus() == EventStatus.OPEN_REGISTRATION
                && "PUBLIC".equalsIgnoreCase(event.getVisibility())
                && OffsetDateTime.now().isBefore(event.getRegistrationDeadline());

        return EventResponse.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .eventType(event.getEventType())
                .organizerType(event.getOrganizerType())
                .organizerUserId(event.getOrganizer() != null ? event.getOrganizer().getId() : null)
                .organizerName(resolveOrganizerName(event))
                .courtId(event.getCourt() != null ? event.getCourt().getId() : null)
                .courtName(event.getCourt() != null ? event.getCourt().getName() : null)
                .location(event.getLocation())
                .startDatetime(event.getStartDatetime())
                .endDatetime(event.getEndDatetime())
                .capacity(event.getCapacity())
                .registrationDeadline(event.getRegistrationDeadline())
                .visibility(event.getVisibility())
                .rulesNotes(event.getRulesNotes())
                .status(event.getStatus().name())
                .registeredCount((int) registered)
                .cancelledCount((int) cancelled)
                .spotsLeft(spotsLeft)
                .isOwner(owner)
                .canManage(manage)
                .canEdit(manage)
                .canCancel(manage && event.getStatus() != EventStatus.CANCELLED)
                .canJoin(joinable)
                .isRegistered(registeredByMe)
                .participants(includeParticipants ? participants(event.getId()) : List.of())
                .build();
    }

    private List<EventParticipantResponse> participants(UUID eventId) {
        return registrationRepository.findAllByEvent_IdAndStatusOrderByRegisteredAtAsc(
                eventId,
                EventRegistrationStatus.REGISTERED
        ).stream().map(registration -> {
            UserEntity user = registration.getUser();
            String name = user.getFullName() != null && !user.getFullName().isBlank()
                    ? user.getFullName()
                    : user.getEmail();
            return EventParticipantResponse.builder()
                    .registrationId(registration.getId())
                    .userId(user.getId())
                    .name(name)
                    .email(user.getEmail())
                    .initials(initials(name))
                    .registeredAt(registration.getRegisteredAt())
                    .checkedInAt(registration.getCheckedInAt())
                    .build();
        }).toList();
    }

    private boolean canManage(EventEntity event, UUID userId) {
        if (userId == null) {
            return false;
        }
        if (hasRole("ROLE_ADMIN")) {
            return true;
        }
        if (event.getOrganizer() != null && userId.equals(event.getOrganizer().getId())) {
            return true;
        }
        return event.getCourt() != null
                && hasRole("ROLE_STAFF")
                && staffAssignmentRepository.existsByCourt_IdAndUser_IdAndIsActiveTrue(event.getCourt().getId(), userId);
    }

    private boolean hasRole(String role) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }

    private String resolveOrganizerName(EventEntity event) {
        if (event.getCourt() != null && event.getCourt().getName() != null) {
            return event.getCourt().getName();
        }
        if (event.getOrganizer() != null) {
            UserEntity organizer = event.getOrganizer();
            return organizer.getFullName() != null && !organizer.getFullName().isBlank()
                    ? organizer.getFullName()
                    : organizer.getEmail();
        }
        return "Court Booking";
    }

    private String initials(String name) {
        String safe = name == null ? "" : name.trim();
        if (safe.isBlank()) {
            return "U";
        }
        String[] parts = safe.split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private String normalize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String normalizeKeyword(String keyword) {
        String value = keyword == null ? "" : keyword.trim();
        return value.isBlank() ? "" : value;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void notifyEventChanged(EventEntity event, UUID actorUserId) {
        for (EventNotificationSubscriptionEntity subscription :
                notificationSubscriptionRepository.findByEventIdAndSubscribedTrueAndEventChangesTrue(event.getId())) {
            sendEventNotification(
                    subscription,
                    actorUserId,
                    "Event updated",
                    event.getTitle() + " has new event information.",
                    "EVENT_UPDATED"
            );
        }
    }

    private void notifySlotAvailableIfNeeded(
            EventEntity event,
            UUID actorUserId,
            int previousSpotsLeft
    ) {
        int registered = (int) registrationRepository.countByEvent_IdAndStatus(
                event.getId(),
                EventRegistrationStatus.REGISTERED
        );
        int nextSpotsLeft = spotsLeft(event, registered);
        if (previousSpotsLeft > 0 || nextSpotsLeft <= 0) {
            return;
        }

        for (EventNotificationSubscriptionEntity subscription :
                notificationSubscriptionRepository.findByEventIdAndSubscribedTrueAndSlotAvailableTrue(event.getId())) {
            sendEventNotification(
                    subscription,
                    actorUserId,
                    "Event slot available",
                    event.getTitle() + " has a new slot available.",
                    "EVENT_SLOT_AVAILABLE"
            );
        }
    }

    private void sendEventNotification(
            EventNotificationSubscriptionEntity subscription,
            UUID actorUserId,
            String subject,
            String content,
            String sourceEventType
    ) {
        if (subscription.getUser() == null || subscription.getUser().getId().equals(actorUserId)) {
            return;
        }
        notificationSender.send(NotificationMessage.builder()
                .channel("IN_APP")
                .recipient(subscription.getUser().getId().toString())
                .subject(subject)
                .content(content)
                .type("event")
                .actionUrl("/events/" + subscription.getEvent().getId())
                .sourceEventType(sourceEventType)
                .sourceAggregateId(subscription.getEvent().getId())
                .build());
    }

    private int spotsLeft(EventEntity event, int registered) {
        int capacity = event == null || event.getCapacity() == null ? 0 : event.getCapacity();
        return Math.max(0, capacity - registered);
    }
}
