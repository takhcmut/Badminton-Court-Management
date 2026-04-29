package com.badmintonclub.modules.court.infrastructure.persistence.entity;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "court_reviews", schema = "app")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourtReview {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "court_id", nullable = false)
    private Court court;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_item_id")
    private BookingItemEntity bookingItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false)
    private Short rating;

    @Column(name = "court_quality_rating")
    private Short courtQualityRating;

    @Column(name = "lighting_rating")
    private Short lightingRating;

    @Column(name = "cleanliness_rating")
    private Short cleanlinessRating;

    @Column(name = "staff_service_rating")
    private Short staffServiceRating;

    @Column(name = "amenities_rating")
    private Short amenitiesRating;

    @Column(name = "value_for_money_rating")
    private Short valueForMoneyRating;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tags", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "published";

    @Column(name = "is_pinned", nullable = false)
    @Builder.Default
    private Boolean pinned = false;

    @Column(name = "owner_reply_message", columnDefinition = "TEXT")
    private String ownerReplyMessage;

    @Column(name = "owner_reply_created_at")
    private OffsetDateTime ownerReplyCreatedAt;

    @Column(name = "owner_reply_updated_at")
    private OffsetDateTime ownerReplyUpdatedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (tags == null) {
            tags = new ArrayList<>();
        }
        if (status == null || status.isBlank()) {
            status = "published";
        }
        if (pinned == null) {
            pinned = false;
        }
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    public void preUpdate() {
        if (tags == null) {
            tags = new ArrayList<>();
        }
        updatedAt = OffsetDateTime.now();
    }
}
