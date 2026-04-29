package com.badmintonclub.modules.event.application;

import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.event.EventNotificationSubscriptionRequest;
import com.badmintonclub.common.response.event.EventNotificationOptionsResponse;
import com.badmintonclub.common.response.event.EventNotificationSubscriptionResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventNotificationSubscriptionEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventNotificationSubscriptionRepository;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class EventNotificationSubscriptionService {

    private final EventNotificationSubscriptionRepository subscriptionRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final CurrentUserFacade currentUserFacade;

    @Transactional(readOnly = true)
    public EventNotificationSubscriptionResponse getSubscription(UUID eventId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        ensureEventExists(eventId);
        return subscriptionRepository.findByEventIdAndUserId(eventId, userId)
                .map(this::toResponse)
                .orElse(null);
    }

    public EventNotificationSubscriptionResponse saveSubscription(UUID eventId, EventNotificationSubscriptionRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventEntity event = ensureEventExists(eventId);
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));

        EventNotificationSubscriptionEntity subscription = subscriptionRepository
                .findByEventIdAndUserId(eventId, userId)
                .orElseGet(() -> EventNotificationSubscriptionEntity.builder()
                        .event(event)
                        .user(user)
                        .build());

        subscription.setOneDayBefore(defaultBoolean(request.oneDayBefore(), true));
        subscription.setOneHourBefore(defaultBoolean(request.oneHourBefore(), true));
        subscription.setRegistrationOpens(defaultBoolean(request.registrationOpens(), false));
        subscription.setEventChanges(defaultBoolean(request.eventChanges(), true));
        subscription.setSlotAvailable(defaultBoolean(request.slotAvailable(), false));
        subscription.setSubscribed(true);

        return toResponse(subscriptionRepository.save(subscription));
    }

    public EventNotificationSubscriptionResponse deleteSubscription(UUID eventId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        EventEntity event = ensureEventExists(eventId);
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));
        EventNotificationSubscriptionEntity subscription = subscriptionRepository
                .findByEventIdAndUserId(eventId, userId)
                .orElseGet(() -> EventNotificationSubscriptionEntity.builder()
                        .event(event)
                        .user(user)
                        .build());
        subscription.setSubscribed(false);
        return toResponse(subscriptionRepository.save(subscription));
    }

    private EventEntity ensureEventExists(UUID eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Event was not found"));
    }

    private EventNotificationSubscriptionResponse toResponse(EventNotificationSubscriptionEntity subscription) {
        return new EventNotificationSubscriptionResponse(
                subscription.getId(),
                subscription.getEvent().getId(),
                subscription.getSubscribed(),
                new EventNotificationOptionsResponse(
                        subscription.getOneDayBefore(),
                        subscription.getOneHourBefore(),
                        subscription.getRegistrationOpens(),
                        subscription.getEventChanges(),
                        subscription.getSlotAvailable()
                ),
                subscription.getSubscribedAt(),
                subscription.getUpdatedAt()
        );
    }

    private boolean defaultBoolean(Boolean value, boolean fallback) {
        return value == null ? fallback : value;
    }
}
