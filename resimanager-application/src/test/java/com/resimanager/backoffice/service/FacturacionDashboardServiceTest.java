package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.FacturacionResumen;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.port.out.FacturaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FacturacionDashboardServiceTest {

    private final FacturaRepositoryPort facturaPort = mock(FacturaRepositoryPort.class);
    private final GastoExtraRepositoryPort gastoPort = mock(GastoExtraRepositoryPort.class);
    private final FacturacionDashboardService service =
            new FacturacionDashboardService(facturaPort, gastoPort);

    private Factura factura(EstadoFactura estado, String total) {
        Factura f = new Factura();
        f.setEstado(estado);
        f.setTotal(new BigDecimal(total));
        return f;
    }

    @Test
    void agregaFacturasYGastosDelPeriodo() {
        when(facturaPort.listarPorConjuntoYPeriodo(1, "2026-12")).thenReturn(List.of(
                factura(EstadoFactura.EMITIDA, "100.00"),
                factura(EstadoFactura.EMITIDA, "20.00"),
                factura(EstadoFactura.PAGADA, "50.00")));

        GastoExtra gasto = new GastoExtra();
        gasto.setEstado(EstadoGasto.APLICADO);
        gasto.setPeriodoAplicado("2026-12");
        gasto.setMontoTotal(new BigDecimal("1000.00"));
        when(gastoPort.listarPorAmbito(1, null)).thenReturn(List.of(gasto));

        FacturacionResumen r = service.obtenerResumen(1, "2026-12");

        assertThat(r.totalFacturas()).isEqualTo(3);
        assertThat(r.emitidas()).isEqualTo(2);
        assertThat(r.pagadas()).isEqualTo(1);
        assertThat(r.montoTotal()).isEqualByComparingTo("170.00");
        assertThat(r.montoPagado()).isEqualByComparingTo("50.00");
        assertThat(r.montoPendiente()).isEqualByComparingTo("120.00");
        assertThat(r.gastosAplicados()).isEqualTo(1);
        assertThat(r.montoGastos()).isEqualByComparingTo("1000.00");
    }
}
