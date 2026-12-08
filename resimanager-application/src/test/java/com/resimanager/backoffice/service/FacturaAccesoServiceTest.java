package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropietarioRepositoryPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FacturaAccesoServiceTest {

    private final ContextoAccesoService contextoAccesoService = mock(ContextoAccesoService.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final PropietarioRepositoryPort propietarioPort = mock(PropietarioRepositoryPort.class);
    private final FacturaAccesoService service =
            new FacturaAccesoService(contextoAccesoService, personaPort, propietarioPort);

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("owner", null, List.of()));
        Persona persona = new Persona();
        persona.setId(50);
        when(personaPort.buscarPorUsuario("owner")).thenReturn(Optional.of(persona));

        Propietario relacion = new Propietario();
        relacion.setPropiedadId(10);
        when(propietarioPort.listarPorPersona(50)).thenReturn(List.of(relacion));

        when(contextoAccesoService.contextoActual())
                .thenReturn(new ContextoAccesoService.ContextoJwt("CONJUNTO", 1, 4));
    }

    @Test
    void propietarioAccedeASuUnidad() {
        autenticar();
        assertThatCode(() -> service.validarAcceso(1, 10)).doesNotThrowAnyException();
    }

    @Test
    void propietarioNoAccedeAUnidadAjena() {
        autenticar();
        assertThatThrownBy(() -> service.validarAcceso(1, 20))
                .isInstanceOf(AccessDeniedException.class);
    }
}
