package com.badmintonclub.modules.club.infrastructure.persistence.projection;

import java.time.Instant;
import java.util.UUID;

public interface ClubJoinRequestViewProjection {
    UUID getId();
    UUID getUserId();
    String getFullName();
    String getEmail();
    String getMessage();
    Instant getCreatedAt();
}
