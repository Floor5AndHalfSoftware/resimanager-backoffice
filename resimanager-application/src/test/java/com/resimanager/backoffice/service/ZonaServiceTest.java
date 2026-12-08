package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Conjunto;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ZonaServiceTest {

    private final ZonaRepositoryPort zonaPort = mock(ZonaRepositoryPort.class);
    private final ConjuntoRepositoryPort conjuntoPort = mock(ConjuntoRepositoryPort.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final ZonaService service = new ZonaService(zonaPort, conjuntoPort, personaPort);

    private void conjuntoExiste() {
        Conjunto conjunto = new Conjunto();
        conjunto.setId(1);
        when(conjuntoPort.buscarPorId(1)).thenReturn(Optional.of(conjunto));
    }

    private void personaExiste() {
        Persona persona = new Persona();
        persona.setId(9);
        when(personaPort.buscarPorUsuario("admin")).thenReturn(Optional.of(persona));
    }

    @Test
    void creaTorreValida() {
        conjuntoExiste();
        personaExiste();
        when(zonaPort.existePorConjuntoYNombre(1, "Torre A")).thenReturn(false);
        when(zonaPort.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Zona zona = service.crearZona(1, TipoZona.EDIFICIO, "Torre A", 10, 4, 0, "admin", "TEST");

        assertThat(zona.getTipo()).isEqualTo(TipoZona.EDIFICIO);
        assertThat(zona.getPisos()).isEqualTo(10);
        assertThat(zona.getUnidadesPorPiso()).isEqualTo(4);
        assertThat(zona.getSts()).isEqualTo("A");
    }

    @Test
    void torreSinPisosFalla() {
        conjuntoExiste();
        personaExiste();
        when(zonaPort.existePorConjuntoYNombre(1, "Torre A")).thenReturn(false);

        assertThatThrownBy(() -> service.crearZona(1, TipoZona.EDIFICIO, "Torre A", null, 4, 0, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("pisos");
    }

    @Test
    void nombreDuplicadoFalla() {
        conjuntoExiste();
        when(zonaPort.existePorConjuntoYNombre(1, "Torre A")).thenReturn(true);

        assertThatThrownBy(() -> service.crearZona(1, TipoZona.CASAS, "Torre A", null, null, 0, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Ya existe");
    }

    @Test
    void casasIgnoraPisos() {
        conjuntoExiste();
        personaExiste();
        when(zonaPort.existePorConjuntoYNombre(1, "Casas")).thenReturn(false);
        when(zonaPort.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Zona zona = service.crearZona(1, TipoZona.CASAS, "Casas", 3, 3, 0, "admin", "TEST");

        assertThat(zona.getPisos()).isNull();
        assertThat(zona.getUnidadesPorPiso()).isNull();
    }
}
