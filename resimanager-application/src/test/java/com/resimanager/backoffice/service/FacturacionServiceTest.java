package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
import com.resimanager.backoffice.domain.model.enums.TipoUnidad;
import com.resimanager.backoffice.domain.port.in.MonedaUseCase;
import com.resimanager.backoffice.domain.port.in.TarifaUseCase;
import com.resimanager.backoffice.domain.port.out.FacturaLineaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.FacturaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoProrrateoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaApartamento;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaCasaPuesto;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaRegistry;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FacturacionServiceTest {

    private final PropiedadRepositoryPort propiedadPort = mock(PropiedadRepositoryPort.class);
    private final FacturaRepositoryPort facturaPort = mock(FacturaRepositoryPort.class);
    private final FacturaLineaRepositoryPort lineaPort = mock(FacturaLineaRepositoryPort.class);
    private final TarifaUseCase tarifaUseCase = mock(TarifaUseCase.class);
    private final MonedaUseCase monedaUseCase = mock(MonedaUseCase.class);
    private final GastoProrrateoRepositoryPort prorrateoPort = mock(GastoProrrateoRepositoryPort.class);
    private final GastoExtraRepositoryPort gastoExtraPort = mock(GastoExtraRepositoryPort.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);
    private final CalculadoraCuotaRegistry registry = new CalculadoraCuotaRegistry(
            List.of(new CalculadoraCuotaApartamento(), new CalculadoraCuotaCasaPuesto()));
    private final FacturacionService service = new FacturacionService(propiedadPort, facturaPort, lineaPort,
            prorrateoPort, gastoExtraPort, tarifaUseCase, registry, monedaUseCase, personaPort, auditoria);

    @BeforeEach
    void setUp() {
        Persona persona = new Persona();
        persona.setId(1);
        when(personaPort.buscarPorUsuario("admin")).thenReturn(Optional.of(persona));

        Propiedad apto = new Propiedad();
        apto.setPpid(10);
        apto.setPpConjId(1);
        apto.setPpZonId(3);
        apto.setPpNumero("A-101");
        apto.setPpTipoUnidad(TipoUnidad.APARTAMENTO);
        apto.setPpAreaM2(new BigDecimal("80.00"));
        apto.setPpHabitaciones(3);
        when(propiedadPort.listarActivasPorConjunto(1)).thenReturn(List.of(apto));

        ConfiguracionTarifa tarifa = new ConfiguracionTarifa();
        tarifa.setMonedaId(2);
        tarifa.setCuotaBase(new BigDecimal("100.00"));
        tarifa.setFactorArea(new BigDecimal("2.000000"));
        tarifa.setFactorHabitacion(new BigDecimal("10.000000"));
        tarifa.setTarifaPlataforma(new BigDecimal("1.00"));
        when(tarifaUseCase.resolverPara(any(), any(LocalDate.class))).thenReturn(tarifa);

        when(facturaPort.guardar(any())).thenAnswer(inv -> {
            Factura f = inv.getArgument(0);
            f.setId(1);
            return f;
        });
        when(lineaPort.guardar(any())).thenAnswer(inv -> inv.getArgument(0));
        when(prorrateoPort.listarPorPropiedad(10)).thenReturn(List.of());
    }

    @Test
    void generaFacturaConDesglose() {
        when(facturaPort.buscarActivaPorPropiedadYPeriodo(10, "2026-12")).thenReturn(Optional.empty());

        List<Factura> facturas = service.generar(1, null, "2026-12", null, "admin", "TEST");

        assertThat(facturas).hasSize(1);
        assertThat(facturas.get(0).getTotal()).isEqualByComparingTo("291.00");
        assertThat(facturas.get(0).getEstado()).isEqualTo(EstadoFactura.EMITIDA);
        verify(lineaPort, times(4)).guardar(any());
    }

    @Test
    void rechazaPeriodoDuplicado() {
        Factura existente = new Factura();
        existente.setId(5);
        when(facturaPort.buscarActivaPorPropiedadYPeriodo(10, "2026-12")).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.generar(1, null, "2026-12", null, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Ya existe");
    }

    @Test
    void rechazaPeriodoInvalido() {
        assertThatThrownBy(() -> service.generar(1, null, "2026-13-xx", null, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Período inválido");
    }
}
