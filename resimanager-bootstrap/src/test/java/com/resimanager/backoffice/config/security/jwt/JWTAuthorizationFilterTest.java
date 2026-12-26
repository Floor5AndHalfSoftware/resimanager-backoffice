package com.resimanager.backoffice.config.security.jwt;

import com.resimanager.backoffice.service.JwtService;
import com.resimanager.backoffice.utils.Constants;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class JWTAuthorizationFilterTest {

    private final JWTAuthorizationFilter filter =
            new JWTAuthorizationFilter(mock(AuthenticationManager.class));
    private final JwtService jwtService = new JwtService(30);

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private String accessToken() {
        return jwtService.generarToken("juan", 1, "Juan", "Perez", "j@x.com", "V-1", Set.of("ROLE_USER"));
    }

    @Test
    void unRefreshOpacoEsRechazadoComoAccess() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer un-token-opaco-que-no-es-jwt");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (rq, rs) -> { });

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("INVALID_TOKEN");
    }

    @Test
    void tokenExpiradoDevuelve401ConCodigo() throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(MessageDigest.getInstance("SHA-512")
                .digest(Constants.SUPER_SECRET_KEY.getBytes(StandardCharsets.UTF_8)));
        String expirado = Jwts.builder()
                .subject("juan")
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key)
                .compact();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + expirado);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (rq, rs) -> { });

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("ACCESS_TOKEN_EXPIRED");
    }

    @Test
    void accessTokenPorHeaderAutentica() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + accessToken());
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continuo = new AtomicBoolean(false);
        FilterChain chain = (rq, rs) -> continuo.set(true);

        filter.doFilter(request, response, chain);

        assertThat(continuo).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("juan");
    }

    @Test
    void accessTokenPorCookieAutentica() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("jwt", accessToken()));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continuo = new AtomicBoolean(false);

        filter.doFilter(request, response, (rq, rs) -> continuo.set(true));

        assertThat(continuo).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("juan");
    }

    @Test
    void sinTokenContinuaSinAutenticar() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continuo = new AtomicBoolean(false);

        filter.doFilter(request, response, (rq, rs) -> continuo.set(true));

        assertThat(continuo).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
