package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifica que la seguridad por metodo quede enganchada a PermissionService:
 * un perfil sin permiso es rechazado (AccessDeniedException -> HTTP 403 en el filtro web).
 */
@SpringJUnitConfig(MethodSecurityPermissionTest.Config.class)
class MethodSecurityPermissionTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        PermissionService permissionService() {
            return mock(PermissionService.class);
        }

        @Bean
        ServicioFinanciero servicioFinanciero() {
            return new ServicioFinanciero();
        }
    }

    static class ServicioFinanciero {
        @PreAuthorize("@permissionService.hasPermission('FACTURACION','VIS')")
        public String consultar() {
            return "ok";
        }
    }

    @Autowired
    private ServicioFinanciero servicioFinanciero;

    @Autowired
    private PermissionService permissionService;

    @Test
    void deniegaCuandoElPerfilNoTienePermiso() {
        when(permissionService.hasPermission("FACTURACION", "VIS")).thenReturn(false);

        assertThatThrownBy(() -> servicioFinanciero.consultar())
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void permiteCuandoElPerfilTienePermiso() {
        when(permissionService.hasPermission("FACTURACION", "VIS")).thenReturn(true);

        assertThat(servicioFinanciero.consultar()).isEqualTo("ok");
    }
}
