package com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper;

import java.util.Map;

public interface AmenitiesJsonSerializer {
    String toJson(Map<String, Object> amenities);
}