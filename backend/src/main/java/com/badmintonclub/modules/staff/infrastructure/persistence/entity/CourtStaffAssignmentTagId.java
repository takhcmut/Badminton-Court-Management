package com.badmintonclub.modules.staff.infrastructure.persistence.entity;

import java.io.Serializable;
import java.util.UUID;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class CourtStaffAssignmentTagId implements Serializable {
    private UUID assignment;
    private UUID tag;
}