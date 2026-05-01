package com.badmintonclub.common.response.membership;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MembershipSubscriptionResponse {
    private UUID id;
    private UUID packageId;
    private String packageName;
    private Integer discountPercent;
    private String status;
    private OffsetDateTime startsAt;
    private OffsetDateTime expiresAt;
    private String paymentUrl;
    private Long paymentAmount;
}
