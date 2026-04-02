package com.badmintonclub.modules.staff.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.staff.domain.dto.AssignableStaffUserDto;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetAssignableStaffUsers {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<AssignableStaffUserDto> execute(String keyword) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim();

        List<UserEntity> users = normalizedKeyword.isEmpty()
                ? userRepository.findActiveUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE)
                : userRepository.searchUsersByGlobalRole(
                        GlobalRole.STAFF,
                        UserStatus.ACTIVE,
                        normalizedKeyword
                );

        return users.stream().map(this::toDto).toList();
    }
    private AssignableStaffUserDto toDto(UserEntity user) {
        return AssignableStaffUserDto.builder()
                .userId(user.getId())
                .fullName(user.getFullName() == null ? "" : user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone() == null ? "" : user.getPhone())
                .build();
    }
}