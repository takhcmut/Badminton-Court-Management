package com.badmintonclub.modules.staff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.staff.domain.dto.AssignableStaffUserDto;

@ExtendWith(MockitoExtension.class)
class GetAssignableStaffUsersTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private GetAssignableStaffUsers getAssignableStaffUsers;

    @Test
    void execute_UsesFindActiveUsers_WhenKeywordIsBlank() {
        UUID userId = UUID.randomUUID();
        UserEntity user = UserEntity.builder()
                .id(userId)
                .email("staff.blank@example.com")
                .passwordHash("x")
                .fullName(null)
                .phone(null)
                .build();

        when(userRepository.findActiveUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE))
                .thenReturn(List.of(user));

        List<AssignableStaffUserDto> result = getAssignableStaffUsers.execute("   ");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUserId()).isEqualTo(userId);
        assertThat(result.get(0).getFullName()).isEqualTo("");
        assertThat(result.get(0).getPhone()).isEqualTo("");

        verify(userRepository).findActiveUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE);
        verify(userRepository, never()).searchUsersByGlobalRole(eq(GlobalRole.STAFF), eq(UserStatus.ACTIVE), eq(""));
    }

    @Test
    void execute_UsesSearchUsers_WhenKeywordProvided() {
        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .email("alice.staff@example.com")
                .passwordHash("x")
                .fullName("Alice Staff")
                .phone("0123456789")
                .build();

        when(userRepository.searchUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE, "alice"))
                .thenReturn(List.of(user));

        List<AssignableStaffUserDto> result = getAssignableStaffUsers.execute("  alice  ");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEmail()).isEqualTo("alice.staff@example.com");
        assertThat(result.get(0).getFullName()).isEqualTo("Alice Staff");

        verify(userRepository).searchUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE, "alice");
        verify(userRepository, never()).findActiveUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE);
    }

    @Test
    void execute_TreatsNullKeywordAsBlank() {
        when(userRepository.findActiveUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE))
                .thenReturn(List.of());

        List<AssignableStaffUserDto> result = getAssignableStaffUsers.execute(null);

        assertThat(result).isEmpty();
        verify(userRepository).findActiveUsersByGlobalRole(GlobalRole.STAFF, UserStatus.ACTIVE);
    }
}
