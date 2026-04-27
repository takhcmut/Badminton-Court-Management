package com.badmintonclub.modules.club.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.club.domain.model.ClubMemberRole;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.entity.ClubMemberEntity;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubMemberRepository;
import com.badmintonclub.modules.club.infrastructure.persistence.jpa.ClubRepository;

@ExtendWith(MockitoExtension.class)
class ClubAccessServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ClubRepository clubRepository;

    @Mock
    private ClubMemberRepository clubMemberRepository;

    @InjectMocks
    private ClubAccessService clubAccessService;

    @Test
    @DisplayName("owner-only users cannot create clubs or send join requests")
    void ownerOnlyUsersCannotCreateOrJoinClubs() {
        UUID ownerId = UUID.randomUUID();
        UserEntity owner = user(ownerId, GlobalRole.OWNER);
        when(userRepository.findByIdWithRoles(ownerId)).thenReturn(Optional.of(owner));

        assertThatThrownBy(() -> clubAccessService.assertCanCreateClub(ownerId))
            .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> clubAccessService.assertCanRequestToJoinClub(ownerId))
            .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("player can create clubs and send join requests")
    void playerCanCreateAndJoinClubs() {
        UUID playerId = UUID.randomUUID();
        UserEntity player = user(playerId, GlobalRole.GUEST_PLAYER);
        when(userRepository.findByIdWithRoles(playerId)).thenReturn(Optional.of(player));

        clubAccessService.assertCanCreateClub(playerId);
        clubAccessService.assertCanRequestToJoinClub(playerId);
    }

    @Test
    @DisplayName("owner with explicit club role can manage from membership, not account role")
    void ownerWithClubMembershipUsesExplicitClubRole() {
        UUID ownerId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();
        UserEntity owner = user(ownerId, GlobalRole.OWNER);

        ClubEntity club = ClubEntity.builder()
            .id(clubId)
            .leaderUserId(UUID.randomUUID())
            .isActive(true)
            .build();
        ClubMemberEntity membership = ClubMemberEntity.builder()
            .clubId(clubId)
            .userId(ownerId)
            .role(ClubMemberRole.MANAGER)
            .isActive(true)
            .build();

        when(userRepository.findByIdWithRoles(ownerId)).thenReturn(Optional.of(owner));
        when(clubRepository.findByIdAndDeletedAtIsNull(clubId)).thenReturn(Optional.of(club));
        when(clubMemberRepository.findByClubIdAndUserIdAndIsActiveTrue(clubId, ownerId))
            .thenReturn(Optional.of(membership));

        assertThat(clubAccessService.canManageClub(ownerId, clubId)).isTrue();
        assertThat(clubAccessService.canAdminClub(ownerId, clubId)).isFalse();
    }

    @Test
    @DisplayName("system admin can manage and admin any club")
    void systemAdminCanManageAnyClub() {
        UUID adminId = UUID.randomUUID();
        UUID clubId = UUID.randomUUID();
        UserEntity admin = user(adminId, GlobalRole.ADMIN);
        when(userRepository.findByIdWithRoles(adminId)).thenReturn(Optional.of(admin));

        assertThat(clubAccessService.canManageClub(adminId, clubId)).isTrue();
        assertThat(clubAccessService.canAdminClub(adminId, clubId)).isTrue();
    }

    @Test
    @DisplayName("admin and manager removal permissions match club matrix")
    void removalPermissionsFollowMatrix() {
        assertThat(clubAccessService.canRemoveRole(ClubMemberRole.ADMIN, ClubMemberRole.MANAGER)).isTrue();
        assertThat(clubAccessService.canRemoveRole(ClubMemberRole.ADMIN, ClubMemberRole.MEMBER)).isTrue();
        assertThat(clubAccessService.canRemoveRole(ClubMemberRole.MANAGER, ClubMemberRole.MEMBER)).isTrue();
        assertThat(clubAccessService.canRemoveRole(ClubMemberRole.MANAGER, ClubMemberRole.MANAGER)).isFalse();
        assertThat(clubAccessService.canRemoveRole(ClubMemberRole.MEMBER, ClubMemberRole.MEMBER)).isFalse();
    }

    private UserEntity user(UUID userId, GlobalRole... roles) {
        return UserEntity.builder()
            .id(userId)
            .email(userId + "@example.com")
            .globalRoles(Set.of(roles))
            .build();
    }
}
