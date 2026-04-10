package com.badmintonclub.modules.auth.application;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.modules.auth.domain.model.UserStatus;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SearchActiveUsers {

    private final UserRepository userRepository;
    private final CurrentUserFacade currentUserFacade;

    public List<Map<String, Object>> execute(String keyword) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();

        String normalizedKeyword = keyword == null ? "" : keyword.trim();

        if (normalizedKeyword.length() < 2) {
            return List.of();
        }

        List<UserEntity> users = userRepository.searchActiveUsers(UserStatus.ACTIVE, normalizedKeyword);

        return users.stream()
                .filter(user -> !user.getId().equals(currentUserId))
                .limit(10)
                .map(user -> Map.<String, Object>of(
                        "id", user.getId(),
                        "fullName", user.getFullName() != null ? user.getFullName() : "",
                        "email", user.getEmail() != null ? user.getEmail() : "",
                        "phone", user.getPhone() != null ? user.getPhone() : ""
                ))
                .toList();
    }
}
