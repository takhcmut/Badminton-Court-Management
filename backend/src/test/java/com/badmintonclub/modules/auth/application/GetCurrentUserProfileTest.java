package com.badmintonclub.modules.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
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

import com.badmintonclub.common.response.auth.CurrentUserProfileResponse;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

@ExtendWith(MockitoExtension.class)
class GetCurrentUserProfileTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;

    @InjectMocks
    private GetCurrentUserProfile query;

    @Test
    @DisplayName("execute should return OWNER without admin role labels")
    void execute_WithOwnerRole_ReturnsOwnerOnly() {
        UUID userId = UUID.randomUUID();
        UserEntity owner = UserEntity.builder()
            .id(userId)
            .email("owner@example.com")
            .fullName("Court Owner")
            .globalRoles(Set.of(GlobalRole.OWNER))
            .build();

        when(userRepository.findByIdWithRoles(userId)).thenReturn(Optional.of(owner));
        when(paymentTransactionRepository.sumAmountByBookedByUserIdAndTransactionTypeAndStatus(
            userId,
            PaymentTransactionType.REFUND,
            PaymentTransactionStatus.PAID
        )).thenReturn(0L);

        CurrentUserProfileResponse response = query.execute(userId);

        assertThat(response.getRoles()).containsExactlyInAnyOrder("OWNER");
        assertThat(response.getRoles()).doesNotContain("ADMIN", "CLUB_LEADER", "CLUB_MEMBER");
    }
}
