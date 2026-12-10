package com.consulos.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MvpRoleAuthorizationReferenceTest {

    @Test
    void allKnownPermissions_shouldBeUnionOfRoleCapabilities() {
        assertThat(MvpRoleAuthorizationReference.allKnownPermissions())
                .contains("usagers:read", "admin:write", "dashboard:limited", "dashboard:recettes")
                .doesNotContain("reseau:write", "users:read");
    }
}
