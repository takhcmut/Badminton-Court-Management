package com.badmintonclub.modules.auth.application;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.auth.CurrentUserProfileResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetCurrentUserProfile {

    private final UserRepository userRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;

    @Transactional(readOnly = true)
    public CurrentUserProfileResponse execute(UUID userId) {
        UserEntity user = userRepository.findByIdWithRoles(userId)
            .orElseThrow(() -> new NotFoundException("404", "User not found"));

        Set<String> roles = user.getGlobalRoles()
            .stream()
            .map(Enum::name)
            .collect(Collectors.toSet());

        Long currentBalance = paymentTransactionRepository
            .sumAmountByBookedByUserIdAndTransactionTypeAndStatus(
                userId,
                PaymentTransactionType.REFUND,
                PaymentTransactionStatus.PAID
            );

        return CurrentUserProfileResponse.builder()
            .id(user.getId())
            .email(user.getEmail())
            .fullName(user.getFullName())
            .phone(user.getPhone())
            .skillLevel(user.getSkillLevel())
            .currentBalance(currentBalance == null ? 0L : currentBalance)
            .createdAt(user.getCreatedAt())
            .roles(roles)
            .build();
    }
}
