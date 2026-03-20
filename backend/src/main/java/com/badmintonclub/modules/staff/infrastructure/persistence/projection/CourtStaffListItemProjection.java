package com.badmintonclub.modules.staff.infrastructure.persistence.projection;

import java.util.UUID;

public interface CourtStaffListItemProjection {
    UUID getAssignmentId();
    UUID getUserId();
    String getFullName();
    String getEmail();
    String getPhone();
    String getNote();
    String getTagsJson();
}