package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Conjunto;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.TipoUnidad;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PropiedadServiceTest {

    private final PropiedadRepositoryPort propiedadPort = mock(PropiedadRepositoryPort.class);
    private final ConjuntoRepositoryPort conjuntoPort = mock(ConjuntoRepositoryPort.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final ZonaRepositoryPort zonaPort = mock(ZonaRepositoryPort.class);
    private final PropiedadService service =
            new PropiedadService(propiedadPort, conjuntoPort, personaPort, zonaPort);

    private Zona zona;

    @BeforeEach
    void setUp() {
        Conjunto conjunto = new Conjunto();
        conjunto.setId(1);
        when(conjuntoPort.buscarPorId(1)).thenReturn(Optional.of(conjunto));
        Persona persona = new Persona();
        persona.setId(9);
        when(personaPort.buscarPorUsuario("admin")).thenReturn(Optional.of(persona));
        when(propiedadPort.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        zona = new Zona();
        zona.setId(3);
        zona.setConjId(1);
        zona.setTipo(TipoZona.EDIFICIO);
        zona.setPisos(10);
        zona.setUnidadesPorPiso(4);
        when(zonaPort.buscarPorId(3)).thenReturn(Optional.of(zona));
    }

    @Test
    void creaApartamentoCompatible() {
        var prop = service.crearPropiedad(1, 3, 2, TipoUnidad.APARTAMENTO, "A-501",
                new BigDecimal("80.00"), 3, 5, new BigDecimal("0.01000000"), "admin", "TEST");

        assertThat(prop.getPpTipoUnidad()).isEqualTo(TipoUnidad.APARTAMENTO);
        assertThat(prop.getPpAreaM2()).isEqualByComparingTo("80.00");
        assertThat(prop.getPpHabitaciones()).isEqualTo(3);
        assertThat(prop.getPpPiso()).isEqualTo(5);
    }

    @Test
    void casaEnEdificioFalla() {
        assertThatThrownBy(() -> service.crearPropiedad(1, 3, 2, TipoUnidad.CASA, "C-1",
                new BigDecimal("100.00"), null, null, BigDecimal.ZERO, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("no es compatible");
    }

    @Test
    void apartamentoSinHabitacionesFalla() {
        assertThatThrownBy(() -> service.crearPropiedad(1, 3, 2, TipoUnidad.APARTAMENTO, "A-1",
                new BigDecimal("50.00"), null, 2, BigDecimal.ZERO, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("habitaciones");
    }

    @Test
    void pisoFueraDeRangoFalla() {
        assertThatThrownBy(() -> service.crearPropiedad(1, 3, 2, TipoUnidad.APARTAMENTO, "A-1",
                new BigDecimal("50.00"), 2, 99, BigDecimal.ZERO, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("fuera del rango");
    }

    @Test
    void sinZonaFalla() {
        assertThatThrownBy(() -> service.crearPropiedad(1, null, 2, TipoUnidad.CASA, "C-1",
                new BigDecimal("100.00"), null, null, BigDecimal.ZERO, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("zona estructural");
    }
}
