package com.badmintonclub.modules.loyalty.application;

import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.response.loyalty.MembershipProgressResponse;
import com.badmintonclub.common.response.loyalty.MembershipResponse;
import com.badmintonclub.common.response.loyalty.MembershipTierResponse;
import com.badmintonclub.common.response.loyalty.XpActivityResponse;
import com.badmintonclub.common.response.loyalty.XpActivitySourceResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.loyalty.infrastructure.persistence.entity.XpActivityEntity;
import com.badmintonclub.modules.loyalty.infrastructure.persistence.jpa.XpActivityRepository;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class MembershipService {

    public static final int ACTIVE_PLAYER_BOOKING_DISCOUNT_PERCENT = 5;
    public static final int PRO_PLAYER_BOOKING_DISCOUNT_PERCENT = 10;
    public static final int COURT_LEGEND_BOOKING_DISCOUNT_PERCENT = 15;

    private static final List<MembershipTierResponse> TIERS = List.of(
            new MembershipTierResponse("Starter", 0, List.of("Basic booking access")),
            new MembershipTierResponse(
                    "Active Player",
                    180,
                    List.of("Small booking discount", "Standard matchmaking visibility")
            ),
            new MembershipTierResponse(
                    "Pro Player",
                    565,
                    List.of("Better booking discount", "Priority matchmaking", "Early tournament access")
            ),
            new MembershipTierResponse(
                    "Court Legend",
                    1100,
                    List.of("Highest discount", "Free guest passes", "Priority event access")
            )
    );

    private static final List<XpActivitySourceResponse> XP_SOURCES = List.of(
            new XpActivitySourceResponse("court_payment", "Paid for court booking", 40),
            new XpActivitySourceResponse("host_checkout_completed", "Hosted booking checkout completed", 30),
            new XpActivitySourceResponse("shared_session_checkout", "Joined shared session and checked out", 25),
            new XpActivitySourceResponse("event_checkin", "Joined club event and checked in successfully", 35),
            new XpActivitySourceResponse("review_submitted", "Submitted review", 15),
            new XpActivitySourceResponse("review_photo_added", "Added review photos", 5),
            new XpActivitySourceResponse("review_helpful_like", "Received helpful likes on review", 2),
            new XpActivitySourceResponse("friend_invite_checkout", "Invited a player who completed checkout", 30)
    );

    private final XpActivityRepository xpActivityRepository;
    private final UserRepository userRepository;
    private final CurrentUserFacade currentUserFacade;
    private final MembershipSubscriptionRepository membershipSubscriptionRepository;

    @Transactional(readOnly = true)
    public MembershipResponse getMyMembership() {
        UUID userId = currentUserFacade.getCurrentUserId();
        int totalXp = xpActivityRepository.sumXpByUserId(userId);
        List<XpActivityResponse> activities = xpActivityRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toActivityResponse)
                .toList();

        return new MembershipResponse(
                totalXp,
                getMembershipProgress(totalXp),
                TIERS,
                activities,
                XP_SOURCES
        );
    }

    @Transactional(readOnly = true)
    public List<XpActivityResponse> getMyXpActivities() {
        UUID userId = currentUserFacade.getCurrentUserId();
        return xpActivityRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toActivityResponse)
                .toList();
    }

    public void recordXpIfAbsent(
            UUID userId,
            String type,
            int xp,
            String description,
            String sourceEntityType,
            UUID sourceEntityId
    ) {
        if (sourceEntityId != null
                && xpActivityRepository.existsByUserIdAndTypeAndSourceEntityTypeAndSourceEntityId(
                userId,
                type,
                sourceEntityType,
                sourceEntityId
        )) {
            return;
        }
        try {
            recordXp(userId, type, xp, description, sourceEntityType, sourceEntityId);
        } catch (DataIntegrityViolationException ignored) {
            // A matching XP source row already exists; reward recording is intentionally idempotent.
        }
    }

    public void recordHelpfulXpCapped(UUID reviewAuthorId, UUID reviewId) {
        recordHelpfulXpCapped(reviewAuthorId, reviewId, reviewId);
    }

    public void recordHelpfulXpCapped(UUID reviewAuthorId, UUID reviewId, UUID helpfulUserId) {
        String helpfulSourceEntityType = helpfulSourceEntityType(reviewId);
        int existing = xpActivityRepository.sumHelpfulLikeXpForReview(
                reviewAuthorId,
                reviewId,
                helpfulSourceEntityType
        );
        if (existing >= 20) {
            return;
        }
        recordXpIfAbsent(reviewAuthorId, "review_helpful_like", Math.min(2, 20 - existing),
                "Received helpful likes on review", helpfulSourceEntityType, helpfulUserId);
    }

    @Transactional(readOnly = true)
    public int getCourtBookingDiscountPercent(UUID userId) {
        if (userId == null) {
            return 0;
        }
        int totalXp = xpActivityRepository.sumXpByUserId(userId);
        MembershipTierResponse currentTier = getMembershipProgress(totalXp).currentTier();
        int tierDiscount = switch (currentTier.tier()) {
            case "Active Player" -> ACTIVE_PLAYER_BOOKING_DISCOUNT_PERCENT;
            case "Pro Player" -> PRO_PLAYER_BOOKING_DISCOUNT_PERCENT;
            case "Court Legend" -> COURT_LEGEND_BOOKING_DISCOUNT_PERCENT;
            default -> 0;
        };
        Integer packageDiscount = membershipSubscriptionRepository.findMaxActiveDiscountPercent(userId, OffsetDateTime.now());
        return Math.max(tierDiscount, packageDiscount == null ? 0 : packageDiscount);
    }

    private void recordXp(
            UUID userId,
            String type,
            int xp,
            String description,
            String sourceEntityType,
            UUID sourceEntityId
    ) {
        if (xp == 0) {
            return;
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));
        xpActivityRepository.save(XpActivityEntity.builder()
                .user(user)
                .type(type)
                .xp(xp)
                .description(description)
                .sourceEntityType(sourceEntityType)
                .sourceEntityId(sourceEntityId)
                .build());
    }

    private MembershipProgressResponse getMembershipProgress(int totalXp) {
        int safeXp = Math.max(0, totalXp);
        int currentIndex = 0;
        for (int index = 0; index < TIERS.size(); index += 1) {
            MembershipTierResponse next = index + 1 < TIERS.size() ? TIERS.get(index + 1) : null;
            if (next == null || safeXp < next.minXp()) {
                currentIndex = index;
                break;
            }
        }

        MembershipTierResponse currentTier = TIERS.get(currentIndex);
        MembershipTierResponse nextTier = currentIndex + 1 < TIERS.size() ? TIERS.get(currentIndex + 1) : null;
        int progress = 100;
        int xpToNext = 0;

        if (nextTier != null) {
            int span = Math.max(1, nextTier.minXp() - currentTier.minXp());
            progress = Math.min(100, Math.max(0, Math.round(((safeXp - currentTier.minXp()) * 100f) / span)));
            xpToNext = Math.max(0, nextTier.minXp() - safeXp);
        }

        return new MembershipProgressResponse(currentTier, nextTier, progress, xpToNext);
    }

    private XpActivityResponse toActivityResponse(XpActivityEntity activity) {
        return new XpActivityResponse(
                activity.getId(),
                activity.getType(),
                activity.getXp(),
                activity.getDescription(),
                activity.getCreatedAt()
        );
    }

    private String helpfulSourceEntityType(UUID reviewId) {
        return "review:" + reviewId;
    }
}
