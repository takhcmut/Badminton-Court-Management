package com.badmintonclub.modules.club.infrastructure.persistence.projection;

import java.time.Instant;
import java.util.UUID;

public interface ClubMemberViewProjection {
    UUID getUserId();
    String getFullName();
    String getEmail();
    String getRole();
    Instant getJoinedAt();
}
