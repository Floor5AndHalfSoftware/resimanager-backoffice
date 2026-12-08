package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.PerfPersZona;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.domain.port.out.AdministradoraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfPersAdministradoraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfPersConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfPersZonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersAdministradoraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import com.resimanager.backoffice.dto.ContextoActualDTO;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ContextoServiceTest {

    private final PersAdministradoraRepositoryPort persAdmin = mock(PersAdministradoraRepositoryPort.class);
    private final PersConjuntoRepositoryPort persConj = mock(PersConjuntoRepositoryPort.class);
    private final PerfPersAdministradoraRepositoryPort perfAdmin = mock(PerfPersAdministradoraRepositoryPort.class);
    private final PerfPersConjuntoRepositoryPort perfConj = mock(PerfPersConjuntoRepositoryPort.class);
    private final PerfPersZonaRepositoryPort perfZona = mock(PerfPersZonaRepositoryPort.class);
    private final AdministradoraRepositoryPort adminPort = mock(AdministradoraRepositoryPort.class);
    private final ConjuntoRepositoryPort conjPort = mock(ConjuntoRepositoryPort.class);
    private final ZonaRepositoryPort zonaPort = mock(ZonaRepositoryPort.class);

    private final ContextoService service = new ContextoService(
            persAdmin, persConj, perfAdmin, perfConj, perfZona, adminPort, conjPort, zonaPort);

    @Test
    void resuelveContextoDeTorre() {
        PerfPersZona asignacion = new PerfPersZona();
        asignacion.setId(1);
        asignacion.setPersonaId(1);
        asignacion.setZonaId(3);
        asignacion.setPerfilId(4);
        asignacion.setSts("A");
        when(perfZona.buscarPorPersonaZonaPerfil(1, 3, 4)).thenReturn(Optional.of(asignacion));

        Zona zona = new Zona();
        zona.setId(3);
        zona.setConjId(1);
        zona.setNombre("Torre A");
        zona.setTipo(TipoZona.EDIFICIO);
        zona.setSts("A");
        when(zonaPort.buscarPorId(3)).thenReturn(Optional.of(zona));

        ContextoActualDTO contexto = service.validarYConstruirContexto(1, "TORRE", 3, 4);

        assertThat(contexto.tipo()).isEqualTo("TORRE");
        assertThat(contexto.entidadId()).isEqualTo(3);
        assertThat(contexto.entidadNombre()).isEqualTo("Torre A");
    }

    @Test
    void torreSinAsignacionFalla() {
        when(perfZona.buscarPorPersonaZonaPerfil(1, 3, 4)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validarYConstruirContexto(1, "TORRE", 3, 4))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no está asignado");
    }
}
