package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.assertj.core.api.Assertions.assertThat;

class RustFsDevControllerSecurityTest {

    @Test
    void rustFsDevControllerRequiresAdminRole() {
        PreAuthorize preAuthorize = RustFsDevController.class.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo("hasRole('ADMIN')");
    }
}
