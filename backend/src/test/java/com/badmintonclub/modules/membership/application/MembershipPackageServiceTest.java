package com.badmintonclub.modules.membership.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.badmintonclub.common.request.membership.CreateMembershipPackageRequest;
import com.badmintonclub.common.response.membership.MembershipSubscriptionResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipPackageEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipPackageRepository;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipSubscriptionRepository;

@ExtendWith(MockitoExtension.class)
class MembershipPackageServiceTest {

    @Mock
    private MembershipPackageRepository packageRepository;

    @Mock
    private MembershipSubscriptionRepository subscriptionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @InjectMocks
    private MembershipPackageService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("owner can create a membership package")
    void createPackage_OwnerCanCreatePackage() {
        UUID ownerId = UUID.randomUUID();
        grantRole("ROLE_OWNER");
        when(currentUserFacade.getCurrentUserId()).thenReturn(ownerId);
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(UserEntity.builder().id(ownerId).build()));
        when(packageRepository.save(org.mockito.ArgumentMatchers.any(MembershipPackageEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.createPackage(new CreateMembershipPackageRequest(
                "Gold",
                "Monthly discount",
                BigDecimal.valueOf(199_000),
                30,
                10
        ));

        assertThat(response.getName()).isEqualTo("Gold");
        assertThat(response.getDiscountPercent()).isEqualTo(10);
    }

    @Test
    @DisplayName("player subscription persists active membership period")
    void subscribe_CreatesActiveSubscription() {
        UUID userId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();
        MembershipPackageEntity membershipPackage = MembershipPackageEntity.builder()
                .id(packageId)
                .name("Gold")
                .price(BigDecimal.valueOf(199_000))
                .durationDays(30)
                .discountPercent(10)
                .active(true)
                .owner(UserEntity.builder().id(UUID.randomUUID()).build())
                .build();
        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(subscriptionRepository.save(org.mockito.ArgumentMatchers.any(MembershipSubscriptionEntity.class)))
                .thenAnswer(invocation -> {
                    MembershipSubscriptionEntity entity = invocation.getArgument(0);
                    entity.prePersist();
                    return entity;
                });

        MembershipSubscriptionResponse response = service.subscribe(packageId);

        assertThat(response.getPackageId()).isEqualTo(packageId);
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        assertThat(response.getExpiresAt()).isAfter(OffsetDateTime.now().plusDays(29));
    }

    private void grantRole(String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "user",
                "password",
                java.util.List.of(new SimpleGrantedAuthority(role))
        ));
    }
}
