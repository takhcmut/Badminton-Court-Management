package com.badmintonclub.modules.club.application;

import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.club.domain.model.ClubMemberRole;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubMemberRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClubRoleSyncService {

    private final UserRepository userRepository;
    private final ClubMemberRepository clubMemberRepository;

    @Transactional
    public void syncClubRoles(UUID userId) {
        UserEntity user = userRepository.findByIdWithRoles(userId).orElse(null);
        if (user == null) {
            return;
        }

        Set<GlobalRole> roles = user.getGlobalRoles();
        boolean isLeader = clubMemberRepository.existsActiveClubRoleByUserId(userId, ClubMemberRole.ADMIN)
            || clubMemberRepository.existsActiveClubRoleByUserId(userId, ClubMemberRole.MANAGER)
            || clubMemberRepository.existsActiveClubRoleByUserId(userId, ClubMemberRole.LEADER);
        boolean isMember = clubMemberRepository.existsActiveClubRoleByUserId(userId, ClubMemberRole.MEMBER);

        if (isLeader) {
            roles.add(GlobalRole.CLUB_LEADER);
        } else {
            roles.remove(GlobalRole.CLUB_LEADER);
        }

        if (isMember) {
            roles.add(GlobalRole.CLUB_MEMBER);
        } else {
            roles.remove(GlobalRole.CLUB_MEMBER);
        }

        userRepository.save(user);
    }
}
