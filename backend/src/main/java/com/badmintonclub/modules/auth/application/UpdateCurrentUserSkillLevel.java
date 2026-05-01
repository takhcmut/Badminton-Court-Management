package com.badmintonclub.modules.auth.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.auth.CurrentUserProfileResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UpdateCurrentUserSkillLevel {

    private static final List<String> ALLOWED_SKILL_LEVELS = List.of(
            "All Levels",
            "Beginner",
            "Beginner-Intermediate",
            "Intermediate",
            "Advanced"
    );

    private final UserRepository userRepository;
    private final GetCurrentUserProfile currentUserProfile;

    @Transactional
    public CurrentUserProfileResponse execute(UUID userId, String rawSkillLevel) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("404", "User not found"));

        user.setSkillLevel(canonicalSkillLevel(rawSkillLevel));
        userRepository.save(user);

        return currentUserProfile.execute(userId);
    }

    private String canonicalSkillLevel(String rawSkillLevel) {
        String value = rawSkillLevel == null ? "" : rawSkillLevel.trim();
        if (value.isBlank()) {
            throw new BadRequestException("400", "Skill level is required");
        }

        return ALLOWED_SKILL_LEVELS.stream()
                .filter(option -> option.equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("400", "Invalid skill level"));
    }
}
