package com.eatnow.backend.admin.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.assertj.core.api.Assertions.assertThat;

class AdminVectorControllerSecurityTest {

    @Test
    void vectorAdminControllerRequiresAdminRole() {
        PreAuthorize preAuthorize = AdminVectorController.class.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo("hasRole('ADMIN')");
    }
}
