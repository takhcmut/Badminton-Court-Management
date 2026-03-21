package com.badmintonclub.modules.staff.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.staff.domain.dto.AssignableStaffUserDto;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetAssignableStaffUsers {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<AssignableStaffUserDto> execute(String keyword) {
        String kw = keyword == null ? null : keyword.trim();

        return userRepository
                .searchUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE, kw)
                .stream()
                .map(user -> AssignableStaffUserDto.builder()
                        .userId(user.getId())
                        .fullName(user.getFullName())
                        .email(user.getEmail())
                        .phone(user.getPhone())
                        .status(user.getStatus() != null ? user.getStatus().name() : null)
                        .build())
                .toList();
    }
}