package com.badmintonclub.modules.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DashboardServiceTest {

    private final DashboardService dashboardService = new DashboardService(
            null,
            null,
            null,
            null,
            null,
            null,
            null
    );

    @Test
    void ownerRoleResolvesToOwnerDashboardEvenWithZeroCourts() {
        String role = dashboardService.resolveDashboardRole("", false, true, false, 0);

        assertThat(role).isEqualTo("OWNER");
    }

    @Test
    void adminDefaultDashboardIsNotOverriddenByOwnedCourts() {
        String role = dashboardService.resolveDashboardRole("", true, false, false, 3);

        assertThat(role).isEqualTo("ADMIN");
    }

    @Test
    void adminCanExplicitlyRequestOwnerDashboard() {
        String role = dashboardService.resolveDashboardRole("OWNER", true, false, false, 0);

        assertThat(role).isEqualTo("OWNER");
    }
}
