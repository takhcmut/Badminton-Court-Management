package com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper;
import java.util.List;

public interface PhotoUrlSanitizer {
    List<String> sanitize(List<String> urls);
}