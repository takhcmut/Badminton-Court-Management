package com.badmintonclub.common.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewBookingInviteRequest {
    private String action; // APPROVE | REJECT
    private String reason;
    private java.util.UUID reviewedByUserId;
}