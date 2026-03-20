package com.badmintonclub.modules.staff.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "court_staff_assignments",
    schema = "app",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_court_staff_assignment", columnNames = {"court_id", "user_id"})
    }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourtStaffAssignmentEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "court_id", nullable = false)
    private Court court;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by")
    private UserEntity assignedBy;

    @Column(name = "assigned_at", nullable = false)
    private OffsetDateTime assignedAt;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "deactivated_at")
    private OffsetDateTime deactivatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deactivated_by")
    private UserEntity deactivatedBy;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime updatedAt;
}