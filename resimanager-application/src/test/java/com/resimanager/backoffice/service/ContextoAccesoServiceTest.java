package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.port.out.PerfPersZonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfilRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import com.resimanager.backoffice.utils.Constants;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class ContextoAccesoServiceTest {

    private final ContextoAccesoService service = new ContextoAccesoService(
            mock(PerfPersZonaRepositoryPort.class),
            mock(PersonaRepositoryPort.class),
            mock(ZonaRepositoryPort.class),
            mock(PerfilRepositoryPort.class));

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComoTorre(Integer zonaId) throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(MessageDigest.getInstance("SHA-512")
                .digest(Constants.SUPER_SECRET_KEY.getBytes(StandardCharsets.UTF_8)));
        String token = Jwts.builder()
                .subject("admin")
                .claim("contextoTipo", "TORRE")
                .claim("contextoEntidadId", zonaId)
                .claim("contextoPerfilId", 4)
                .signWith(key)
                .compact();
        var auth = new UsernamePasswordAuthenticationToken("admin", null, List.of());
        auth.setDetails(token);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void administradorDeTorreAccedeASuZona() throws Exception {
        autenticarComoTorre(3);

        service.validarZona(3);
        assertThat(service.contextoActual().tipo()).isEqualTo("TORRE");
        assertThat(service.contextoActual().entidadId()).isEqualTo(3);
    }

    @Test
    void administradorDeTorreNoAccedeAOtraTorre() throws Exception {
        autenticarComoTorre(3);

        assertThatThrownBy(() -> service.validarZona(4))
                .isInstanceOf(AccessDeniedException.class);
    }
}
