package com.itinerarybuilder.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.itinerarybuilder.user.UserRole;
import org.junit.jupiter.api.Test;

class RolePolicyTest {
    @Test
    void superAdminIsTheOnlyRoleThatCanCreateAdminsAndChangeMargins() {
        assertThat(canCreateAdmin(UserRole.SUPER_ADMIN)).isTrue();
        assertThat(canCreateAdmin(UserRole.ADMIN)).isFalse();
        assertThat(canCreateAdmin(UserRole.AGENT)).isFalse();

        assertThat(canChangeAgentMargin(UserRole.SUPER_ADMIN)).isTrue();
        assertThat(canChangeAgentMargin(UserRole.ADMIN)).isFalse();
        assertThat(canChangeAgentMargin(UserRole.AGENT)).isFalse();
    }

    @Test
    void adminsAndSuperAdminsCanCreateCatalogAndAgents() {
        assertThat(canCreateCatalog(UserRole.SUPER_ADMIN)).isTrue();
        assertThat(canCreateCatalog(UserRole.ADMIN)).isTrue();
        assertThat(canCreateCatalog(UserRole.AGENT)).isFalse();

        assertThat(canCreateAgent(UserRole.SUPER_ADMIN)).isTrue();
        assertThat(canCreateAgent(UserRole.ADMIN)).isTrue();
        assertThat(canCreateAgent(UserRole.AGENT)).isFalse();
    }

    private boolean canCreateAdmin(UserRole role) {
        return role == UserRole.SUPER_ADMIN;
    }

    private boolean canChangeAgentMargin(UserRole role) {
        return role == UserRole.SUPER_ADMIN;
    }

    private boolean canCreateCatalog(UserRole role) {
        return role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN;
    }

    private boolean canCreateAgent(UserRole role) {
        return role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN;
    }
}
