package com.badmintonclub.common.request.booking;

import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateBookingInviteRequest {
    private UUID invitedUserId;
    private UUID invitedByUserId;
    private String message;
}