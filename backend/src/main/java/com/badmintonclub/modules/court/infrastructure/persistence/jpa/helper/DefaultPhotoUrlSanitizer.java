package com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class DefaultPhotoUrlSanitizer implements PhotoUrlSanitizer {
    @Override
    public List<String> sanitize(List<String> urls) {
        if (urls == null) return List.of();
        return urls.stream()
            .filter(u -> u != null && !u.trim().isEmpty())
            .map(String::trim)
            .distinct()
            .toList();
    }
}
