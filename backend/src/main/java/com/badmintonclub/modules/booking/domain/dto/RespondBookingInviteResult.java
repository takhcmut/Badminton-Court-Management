package com.badmintonclub.modules.booking.domain.dto;

import java.util.UUID;

public record RespondBookingInviteResult(
        UUID inviteId,
        String action,
        boolean paymentRequired,
        String paymentUrl,
        String inviteStatus
) {
}
