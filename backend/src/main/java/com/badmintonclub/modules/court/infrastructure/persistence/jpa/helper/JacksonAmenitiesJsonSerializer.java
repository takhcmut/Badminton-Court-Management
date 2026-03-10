package com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper;

import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Component;

@Component
public class JacksonAmenitiesJsonSerializer implements AmenitiesJsonSerializer {

    private final ObjectMapper objectMapper;

    public JacksonAmenitiesJsonSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String toJson(Map<String, Object> amenities) {
        if (amenities == null || amenities.isEmpty()) return "{}";
        try {
            return objectMapper.writeValueAsString(amenities);
        } catch (JsonProcessingException e) {
            throw new PersistenceException("Invalid amenities value", e);
        }
    }
}