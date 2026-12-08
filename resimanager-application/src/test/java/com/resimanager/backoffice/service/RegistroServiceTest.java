package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Conjunto;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.RegistroPropietarioCommand;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PasswordEncoderPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropietarioRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistroServiceTest {

    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final ConjuntoRepositoryPort conjuntoPort = mock(ConjuntoRepositoryPort.class);
    private final PropiedadRepositoryPort propiedadPort = mock(PropiedadRepositoryPort.class);
    private final ZonaRepositoryPort zonaPort = mock(ZonaRepositoryPort.class);
    private final PropietarioRepositoryPort propietarioPort = mock(PropietarioRepositoryPort.class);
    private final PasswordEncoderPort encoder = mock(PasswordEncoderPort.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);
    private final ContextoAccesoService contextoAcceso = mock(ContextoAccesoService.class);

    private final RegistroService service = new RegistroService(personaPort, conjuntoPort, propiedadPort,
            zonaPort, propietarioPort, encoder, auditoria, contextoAcceso);

    private RegistroPropietarioCommand comando() {
        return new RegistroPropietarioCommand(1, 10, "V-12345678", "Ana", "Perez",
                "04140000000", "ana@example.com", "aperez", "clave1234", new BigDecimal("100.00"));
    }

    @BeforeEach
    void setUp() {
        Persona creador = new Persona();
        creador.setId(1);
        when(personaPort.buscarPorId(1)).thenReturn(Optional.of(creador));

        Conjunto conjunto = new Conjunto();
        conjunto.setId(1);
        when(conjuntoPort.buscarPorId(1)).thenReturn(Optional.of(conjunto));

        when(zonaPort.listarActivasPorConjunto(1)).thenReturn(List.of(new Zona()));

        Propiedad propiedad = new Propiedad();
        propiedad.setPpid(10);
        propiedad.setPpConjId(1);
        propiedad.setPpZonId(3);
        when(propiedadPort.buscarPorId(10)).thenReturn(Optional.of(propiedad));

        when(personaPort.existePorDocumento(any())).thenReturn(false);
        when(personaPort.existePorUsuario(any())).thenReturn(false);
        when(personaPort.existePorEmail(any())).thenReturn(false);
        when(encoder.codificar(any())).thenReturn("hash-bcrypt");
        when(personaPort.guardar(any())).thenAnswer(inv -> {
            Persona p = inv.getArgument(0);
            p.setId(50);
            return p;
        });
        when(propietarioPort.guardar(any())).thenAnswer(inv -> {
            com.resimanager.backoffice.domain.model.Propietario rel = inv.getArgument(0);
            rel.setId(60);
            return rel;
        });
    }

    @Test
    void autorregistroExitoso() {
        Persona persona = service.autorregistrar(comando(), "TEST");

        assertThat(persona.getId()).isEqualTo(50);
        assertThat(persona.getPerUsuario()).isEqualTo("aperez");
        assertThat(persona.getPerClave()).isEqualTo("hash-bcrypt");
    }

    @Test
    void sinEstructuraFalla() {
        when(zonaPort.listarActivasPorConjunto(1)).thenReturn(List.of());

        assertThatThrownBy(() -> service.autorregistrar(comando(), "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("estructura");
    }

    @Test
    void documentoDuplicadoFalla() {
        when(personaPort.existePorDocumento("V-12345678")).thenReturn(true);

        assertThatThrownBy(() -> service.autorregistrar(comando(), "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("documento");
    }

    @Test
    void claveCortaFalla() {
        var cmd = new RegistroPropietarioCommand(1, 10, "V-999", "Ana", "Perez",
                "04140000000", "ana2@example.com", "aperez2", "corta", BigDecimal.ONE);

        assertThatThrownBy(() -> service.autorregistrar(cmd, "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("política mínima");
    }
}
