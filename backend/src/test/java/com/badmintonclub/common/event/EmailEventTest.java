package com.badmintonclub.common.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class EmailEventTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailEvent emailEvent;

    @Test
    void sendSimpleMail_UsesMailSender() {
        emailEvent.sendSimpleMail("to@example.com", "subject", "body");

        verify(mailSender, times(1)).send(any(org.springframework.mail.SimpleMailMessage.class));
    }
}
