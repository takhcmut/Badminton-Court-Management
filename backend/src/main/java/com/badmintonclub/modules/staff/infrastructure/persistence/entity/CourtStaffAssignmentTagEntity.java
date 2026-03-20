package com.badmintonclub.modules.staff.infrastructure.persistence.entity;

import java.time.OffsetDateTime;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "court_staff_assignment_tags", schema = "app")
@IdClass(CourtStaffAssignmentTagId.class)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourtStaffAssignmentTagEntity {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private CourtStaffAssignmentEntity assignment;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tag_id", nullable = false)
    private CourtStaffTagEntity tag;

    @Column(name = "assigned_at", nullable = false)
    private OffsetDateTime assignedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by")
    private UserEntity assignedBy;
}