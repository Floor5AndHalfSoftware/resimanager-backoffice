package com.resimanager.backoffice.controller.support;

import com.resimanager.backoffice.domain.model.ContextoRefresh;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.ResultadoRotacionRefresh;
import com.resimanager.backoffice.domain.port.in.RefreshTokenUseCase;
import com.resimanager.backoffice.dto.ContextoDTO;
import com.resimanager.backoffice.dto.LoginResponseJson;
import com.resimanager.backoffice.dto.UserInfoDTO;
import com.resimanager.backoffice.service.ContextoService;
import com.resimanager.backoffice.service.JwtService;
import com.resimanager.backoffice.service.mapper.PersonaMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.resimanager.backoffice.utils.Constants.ACCESS_COOKIE_NAME;
import static com.resimanager.backoffice.utils.Constants.REFRESH_COOKIE_NAME;

/**
 * Emite la sesion (access + refresh + cookies) para login, MFA y ajustes de contexto.
 */
@Service
@RequiredArgsConstructor
public class SesionService {

    private final JwtService jwtService;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final ContextoService contextoService;
    private final PersonaMapper personaMapper;

    @Value("${app.security.cookie-secure}")
    private boolean cookieSecure;

    @Value("${app.security.access-token-ttl-minutes:30}")
    private long accessTokenTtlMinutes;

    @Value("${app.security.refresh-token-ttl-seconds:604800}")
    private long refreshTokenTtlSeconds;

    public LoginResponseJson emitir(Persona persona, HttpServletResponse response) {
        return emitir(persona, response, false);
    }

    public LoginResponseJson emitir(Persona persona, HttpServletResponse response, boolean bearerMode) {
        UserInfoDTO userInfo = personaMapper.toUserInfoDTO(persona);
        List<String> roles = contextoService.getRolesFromProfiles(persona.getId());
        String accessToken = jwtService.generarTokenConContexto(userInfo, null, roles);
        ResultadoRotacionRefresh refresh = refreshTokenUseCase.emitirNuevo(
                persona.getId(), ContextoRefresh.ninguno());

        if (!bearerMode) {
            response.addCookie(accessCookie(accessToken));
            response.addCookie(refreshCookie(refresh.refreshToken(), refreshTokenTtlSeconds));
        }

        List<ContextoDTO> contextos = contextoService.getContextosDisponibles(persona.getId());
        LoginResponseJson.LoginResponseJsonBuilder builder = LoginResponseJson.builder()
                .token(accessToken)
                .type("Bearer")
                .usuario(userInfo)
                .contextosDisponibles(contextos)
                .accessTokenExpiresIn(accessTokenTtlMinutes * 60);
        if (bearerMode) {
            builder.refreshToken(refresh.refreshToken());
        }
        return builder.build();
    }

    public void limpiarCookies(HttpServletResponse response) {
        response.addCookie(accessCookie(null));
        response.addCookie(refreshCookie(null, 0));
    }

    private jakarta.servlet.http.Cookie accessCookie(String value) {
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie(ACCESS_COOKIE_NAME, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge(value == null ? 0 : (int) (accessTokenTtlMinutes * 60));
        cookie.setAttribute("SameSite", cookieSecure ? "None" : "Lax");
        return cookie;
    }

    private jakarta.servlet.http.Cookie refreshCookie(String value, long maxAgeSeconds) {
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie(REFRESH_COOKIE_NAME, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge((int) maxAgeSeconds);
        cookie.setAttribute("SameSite", cookieSecure ? "None" : "Lax");
        return cookie;
    }
}
