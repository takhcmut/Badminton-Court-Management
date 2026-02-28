package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import java.util.List;
import java.util.UUID;

public interface CourtPhotoRepositoryCustom {
    void replace(UUID courtId, List<String> photoUrls);
}