package com.badmintonclub.common.request.booking;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CancelBookingInviteRequest {
    private String reason;
}