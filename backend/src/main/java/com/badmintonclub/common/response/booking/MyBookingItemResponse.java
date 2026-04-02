package com.badmintonclub.common.response.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class MyBookingItemResponse {
    private UUID bookingOrderId;
    private UUID bookingItemId;
    private UUID courtId;

    private String bookingCode;
    private String venueName;
    private String courtName;

    private String status;
    private String paymentStatus;

    private OffsetDateTime startTime;
    private OffsetDateTime endTime;

    private BigDecimal totalPrice;
    private BigDecimal depositAmount;
    private BigDecimal remainingAmount;
    private BigDecimal shareAmount;

    private Integer participantCount;
    private Integer pendingInviteCount;
    private Integer availableSlots;
    private Integer maxParticipants;
    private Integer targetPlayerCount;
    private Boolean playerCountLocked;

    private Boolean canManage;
    private Boolean canCancel;
    private Boolean canPayDeposit;
    private Boolean canShowQr;
    private Boolean bookedByRepresentative;
    private Boolean isRepresentative;

    private OffsetDateTime approvedAt;
    private OffsetDateTime depositExpiredAt;

    private Boolean hasPaidDeposit;
    private Boolean hasUnpaidRequiredInviteShares;
    private Integer unpaidRequiredInviteShareCount;
    private Boolean checkinPaymentReady;

    private UUID participationId;
    private String participationSource;
    private String participationStatus;
    private String participationPaymentStatus;
    private Boolean canAcceptInvite;
    private Boolean canSelfReject;
    private Boolean canSelfCancel;
    private Boolean canPayShare;

    private String manageUrl;
    private String sessionUrl;
    private String rebookUrl;
    private String depositPaymentUrl;
}
