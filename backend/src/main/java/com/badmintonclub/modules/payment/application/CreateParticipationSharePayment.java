package com.badmintonclub.modules.payment.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateParticipationSharePayment {

    private final BookingInviteRepository bookingInviteRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final VnpayService vnpayService;

    @Transactional
    public Map<String, Object> execute(UUID participationId, UUID currentUserId, String clientIp) {
        BookingInviteEntity invite = bookingInviteRepository.findByIdForUpdate(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        if (invite.getInvitedUser() == null || !invite.getInvitedUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("FORBIDDEN_SHARE_PAYMENT", "Only the participant can pay this share");
        }

        if (invite.getCancelledAt() != null || invite.getStatus() == BookingInviteStatus.CANCELLED) {
            throw new BadRequestException("PARTICIPATION_CANCELLED", "Participation has already been cancelled");
        }

        if (invite.getStatus() != BookingInviteStatus.ACCEPTED) {
            throw new BadRequestException("PARTICIPATION_NOT_CONFIRMED", "Only confirmed participation can pay share");
        }

        if (invite.getSharePaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("SHARE_ALREADY_PAID", "Share has already been paid");
        }

        if (invite.getPaymentDueAt() != null && OffsetDateTime.now().isAfter(invite.getPaymentDueAt())) {
            throw new BadRequestException("SHARE_PAYMENT_EXPIRED", "Share payment deadline has passed");
        }

        PaymentTransactionEntity existingPendingTxn = paymentTransactionRepository
                .findFirstByBookingInviteIdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
                        invite.getId(),
                        PaymentTransactionType.INVITE_SHARE,
                        PaymentTransactionStatus.PENDING
                )
                .orElse(null);

        long shareAmount = resolveShareAmount(invite.getBookingItem());

        if (existingPendingTxn != null) {
            existingPendingTxn.setStatus(PaymentTransactionStatus.FAILED);
            existingPendingTxn.setUpdatedAt(OffsetDateTime.now());
            paymentTransactionRepository.save(existingPendingTxn);
        }

        String txnRef = "SP" + System.currentTimeMillis();
        PaymentTransactionEntity txn = PaymentTransactionEntity.builder()
                .id(UUID.randomUUID())
                .bookingItem(invite.getBookingItem())
                .bookingInvite(invite)
                .provider(PaymentProvider.VNPAY)
                .transactionType(PaymentTransactionType.INVITE_SHARE)
                .txnRef(txnRef)
                .amount(shareAmount)
                .status(PaymentTransactionStatus.PENDING)
                .orderInfo("Participation share for booking invite " + invite.getId())
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();

        paymentTransactionRepository.save(txn);

        String paymentUrl = vnpayService.createPaymentUrl(
                txnRef,
                shareAmount,
                txn.getOrderInfo(),
                clientIp
        );

        txn.setPaymentUrl(paymentUrl);
        paymentTransactionRepository.save(txn);

        invite.setSharePaymentStatus(PaymentStatus.PENDING);
        bookingInviteRepository.save(invite);

        return buildResponse(invite, shareAmount, paymentUrl, txnRef);
    }

    private long resolveShareAmount(BookingItemEntity item) {
        BigDecimal shareAmount = item.getShareAmount();
        if (shareAmount == null || shareAmount.signum() <= 0) {
            int targetPlayerCount = item.getTargetPlayerCount() == null ? 0 : item.getTargetPlayerCount();
            if (targetPlayerCount <= 0 || item.getPrice() == null) {
                throw new BadRequestException("INVALID_SHARE_AMOUNT", "Share amount is invalid");
            }

            shareAmount = item.getPrice().divide(BigDecimal.valueOf(targetPlayerCount), 0, RoundingMode.HALF_UP);
        }

        return shareAmount.longValueExact();
    }

    private Map<String, Object> buildResponse(
            BookingInviteEntity invite,
            long amount,
            String paymentUrl,
            String txnRef
    ) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("participationId", invite.getId());
        result.put("bookingItemId", invite.getBookingItem() != null ? invite.getBookingItem().getId() : null);
        result.put("amount", BigDecimal.valueOf(amount));
        result.put("paymentUrl", paymentUrl);
        result.put("txnRef", txnRef);
        result.put("expiredAt", invite.getPaymentDueAt());
        return result;
    }
}
