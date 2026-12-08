package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.port.out.ConfiguracionTarifaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TarifaServiceTest {

    private final ConfiguracionTarifaRepositoryPort tarifaPort = mock(ConfiguracionTarifaRepositoryPort.class);
    private final MonedaRepositoryPort monedaPort = mock(MonedaRepositoryPort.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);
    private final TarifaService service = new TarifaService(tarifaPort, monedaPort, personaPort, auditoria);

    @BeforeEach
    void setUp() {
        Moneda moneda = new Moneda();
        moneda.setId(2);
        when(monedaPort.buscarPorId(2)).thenReturn(Optional.of(moneda));
        Persona persona = new Persona();
        persona.setId(1);
        when(personaPort.buscarPorUsuario("admin")).thenReturn(Optional.of(persona));
    }

    @Test
    void rechazaVigenciaSolapada() {
        ConfiguracionTarifa existente = new ConfiguracionTarifa();
        existente.setVigenciaDesde(LocalDate.of(2026, 1, 1));
        existente.setVigenciaHasta(LocalDate.of(2026, 12, 31));
        when(tarifaPort.listarPorAmbito(1, 3)).thenReturn(List.of(existente));

        assertThatThrownBy(() -> service.crear(1, 3, 2, BigDecimal.TEN, BigDecimal.ONE, null,
                BigDecimal.ONE, LocalDate.of(2026, 6, 1), null, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("solapa");
    }

    @Test
    void creaTarifaValida() {
        when(tarifaPort.listarPorAmbito(1, 3)).thenReturn(List.of());
        when(tarifaPort.guardar(any())).thenAnswer(inv -> {
            ConfiguracionTarifa t = inv.getArgument(0);
            t.setId(7);
            return t;
        });

        ConfiguracionTarifa t = service.crear(1, 3, 2, new BigDecimal("100"), new BigDecimal("2"),
                new BigDecimal("10"), new BigDecimal("1"), LocalDate.of(2026, 1, 1), null,
                "admin", "TEST");

        assertThat(t.getId()).isEqualTo(7);
        assertThat(t.getSts()).isEqualTo("A");
    }

    @Test
    void resuelveTarifaDeZonaOSuFaltaLaDelConjunto() {
        Propiedad propiedad = new Propiedad();
        propiedad.setPpConjId(1);
        propiedad.setPpZonId(3);
        LocalDate fecha = LocalDate.of(2026, 6, 1);

        ConfiguracionTarifa delConjunto = new ConfiguracionTarifa();
        delConjunto.setId(9);
        when(tarifaPort.buscarVigente(1, 3, fecha)).thenReturn(Optional.empty());
        when(tarifaPort.buscarVigente(1, null, fecha)).thenReturn(Optional.of(delConjunto));

        assertThat(service.resolverPara(propiedad, fecha).getId()).isEqualTo(9);
    }
}
