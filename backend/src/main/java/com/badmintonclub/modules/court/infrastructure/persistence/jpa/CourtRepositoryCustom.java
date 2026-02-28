package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import java.util.List;
import java.util.UUID;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

public interface CourtRepositoryCustom {
    UUID insertCourt(Court court);
    int updateCourt(Court court);        
    void replaceCourtPhotos(UUID courtId, List<String> photoUrls);
}