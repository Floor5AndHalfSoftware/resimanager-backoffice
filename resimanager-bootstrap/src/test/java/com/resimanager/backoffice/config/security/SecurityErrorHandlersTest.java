package com.resimanager.backoffice.config.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityErrorHandlersTest {

    @Test
    void sinSesionResponde401() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new JsonAuthenticationEntryPoint().commence(new MockHttpServletRequest(), response,
                new BadCredentialsException("no auth"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("UNAUTHENTICATED");
    }

    @Test
    void sinPermisoResponde403() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new JsonAccessDeniedHandler().handle(new MockHttpServletRequest(), response,
                new AccessDeniedException("denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("FORBIDDEN");
    }
}
