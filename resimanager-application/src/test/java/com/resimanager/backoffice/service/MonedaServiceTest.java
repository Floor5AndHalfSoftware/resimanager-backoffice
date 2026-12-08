package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.model.TasaCambio;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.TasaCambioRepositoryPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MonedaServiceTest {

    private final MonedaRepositoryPort monedaPort = mock(MonedaRepositoryPort.class);
    private final TasaCambioRepositoryPort tasaPort = mock(TasaCambioRepositoryPort.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final MonedaService service = new MonedaService(monedaPort, tasaPort, personaPort);

    @Test
    void resuelveLaTasaVigenteALaFecha() {
        OffsetDateTime fecha = OffsetDateTime.parse("2026-06-01T00:00:00Z");
        TasaCambio tasa = new TasaCambio();
        tasa.setTasa(new BigDecimal("36.50000000"));
        when(tasaPort.buscarVigente(eq(1), eq(2), eq(fecha))).thenReturn(Optional.of(tasa));

        BigDecimal resultado = service.resolverTasa(1, 2, fecha);

        assertThat(resultado).isEqualByComparingTo("36.50000000");
    }

    @Test
    void mismaMonedaDevuelveUno() {
        assertThat(service.resolverTasa(2, 2, OffsetDateTime.now())).isEqualByComparingTo("1");
    }

    @Test
    void sinTasaVigenteFalla() {
        when(tasaPort.buscarVigente(any(), any(), any())).thenReturn(Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> service.resolverTasa(1, 2, OffsetDateTime.now()))
                .isInstanceOf(com.resimanager.backoffice.domain.exception.DomainException.class)
                .hasMessageContaining("No existe tasa");
    }

    @Test
    void creaMonedaNormalizandoCodigo() {
        when(monedaPort.buscarPorCodigo("USD")).thenReturn(Optional.empty());
        when(personaPort.buscarPorUsuario("admin")).thenReturn(Optional.of(persona()));
        when(monedaPort.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Moneda moneda = service.crearMoneda("usd", "Dolar", "$", "R", "admin", "TEST");

        assertThat(moneda.getCodIso()).isEqualTo("USD");
        assertThat(moneda.getSts()).isEqualTo("A");
    }

    private com.resimanager.backoffice.domain.model.Persona persona() {
        com.resimanager.backoffice.domain.model.Persona p = new com.resimanager.backoffice.domain.model.Persona();
        p.setId(1);
        return p;
    }
}
