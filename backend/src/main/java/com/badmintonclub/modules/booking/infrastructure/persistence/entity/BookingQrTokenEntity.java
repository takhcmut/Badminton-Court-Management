package com.badmintonclub.modules.booking.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.badmintonclub.modules.payment.domain.model.QrPurpose;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "booking_qr_tokens", schema = "app")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class BookingQrTokenEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_item_id")
    private BookingItemEntity bookingItem;

    @Column(nullable = false, unique = true, length = 255)
    private String token;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, length = 50)
    private QrPurpose purpose;

    @Column(nullable = false)
    private OffsetDateTime expiredAt;

    private OffsetDateTime usedAt;

    private UUID createdBy;

    @Column(nullable = false)
    private OffsetDateTime createdAt;
}