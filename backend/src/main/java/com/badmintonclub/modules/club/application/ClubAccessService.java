package com.badmintonclub.modules.club.application;

import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.club.domain.model.ClubMemberRole;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubMemberRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClubAccessService {

    private final UserRepository userRepository;
    private final ClubRepository clubRepository;
    private final ClubMemberRepository clubMemberRepository;

    public UserEntity getUserOrThrow(UUID userId) {
        return userRepository.findByIdWithRoles(userId)
            .orElseThrow(() -> new ForbiddenException("403", "User not found"));
    }

    public boolean isAdmin(UUID userId) {
        return isAdmin(getUserOrThrow(userId));
    }

    public boolean isAdmin(UserEntity user) {
        Set<GlobalRole> roles = user.getGlobalRoles();
        return roles != null && roles.contains(GlobalRole.ADMIN);
    }

    public ClubEntity getActiveClubOrThrow(UUID clubId) {
        ClubEntity club = clubRepository.findByIdAndDeletedAtIsNull(clubId)
            .orElseThrow(() -> new NotFoundException("404", "Club not found with id: " + clubId));

        if (!Boolean.TRUE.equals(club.getIsActive())) {
            throw new NotFoundException("404", "Club not found with id: " + clubId);
        }

        return club;
    }

    public boolean canManageClub(UUID userId, UUID clubId) {
        ClubEntity club = clubRepository.findByIdAndDeletedAtIsNull(clubId).orElse(null);
        if (club == null || !Boolean.TRUE.equals(club.getIsActive())) {
            return false;
        }
        if (userId.equals(club.getLeaderUserId())) {
            return true;
        }
        return clubMemberRepository.existsByClubIdAndUserIdAndRoleAndIsActiveTrue(
            clubId,
            userId,
            ClubMemberRole.LEADER
        );
    }

    public void assertCanManageClub(UUID userId, UUID clubId) {
        if (!canManageClub(userId, clubId)) {
            throw new ForbiddenException("403", "You do not have permission to manage this club");
        }
    }
}
