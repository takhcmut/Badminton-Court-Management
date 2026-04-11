package com.badmintonclub.modules.club.infrastructure.persistence.projection;

import java.time.Instant;
import java.util.UUID;

public interface ClubInvitationViewProjection {
    UUID getId();
    UUID getClubId();
    String getClubName();
    String getCity();
    String getDistrict();
    String getClubImageUrl();
    String getInvitedByName();
    String getInvitedByEmail();
    Instant getInvitedAt();
}
