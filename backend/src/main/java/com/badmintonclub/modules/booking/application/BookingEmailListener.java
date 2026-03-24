package com.badmintonclub.modules.booking.application;

import org.springframework.beans.factory.annotation.Autowired;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.common.event.DomainEventListener;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.dto.BookingOrderCreatedEvent;

public class BookingEmailListener implements DomainEventListener<BookingOrderCreatedEvent>{
    @Autowired
    private EmailService emailService; 
    @Autowired 
    UserRepository userRepository;

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof BookingOrderCreatedEvent;
    }

    @Override
    public void onEvent(BookingOrderCreatedEvent event) {
        String toEmail = userRepository.findById(event.bookedByUserId()).stream().map(UserEntity::getEmail).findFirst().orElse("");
        emailService.sendSimpleMail(toEmail, event.eventType(), "Your Booking Is Created");
    }
}
