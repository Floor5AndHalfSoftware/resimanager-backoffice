package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.FacturacionResumen;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.port.in.FacturacionDashboardUseCase;
import com.resimanager.backoffice.domain.port.out.FacturaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FacturacionDashboardService implements FacturacionDashboardUseCase {

    private final FacturaRepositoryPort facturaRepositoryPort;
    private final GastoExtraRepositoryPort gastoExtraRepositoryPort;

    @Override
    @Transactional(readOnly = true)
    public FacturacionResumen obtenerResumen(Integer conjuntoId, String periodo) {
        List<com.resimanager.backoffice.domain.model.Factura> facturas =
                facturaRepositoryPort.listarPorConjuntoYPeriodo(conjuntoId, periodo);

        long pagadas = facturas.stream().filter(f -> f.getEstado() == EstadoFactura.PAGADA).count();
        long emitidas = facturas.stream().filter(f -> f.getEstado() == EstadoFactura.EMITIDA).count();
        long vencidas = facturas.stream().filter(f -> f.getEstado() == EstadoFactura.VENCIDA).count();

        BigDecimal total = facturas.stream().map(f -> nz(f.getTotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pagado = facturas.stream()
                .filter(f -> f.getEstado() == EstadoFactura.PAGADA)
                .map(f -> nz(f.getTotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pendiente = total.subtract(pagado);

        List<GastoExtra> gastos = gastoExtraRepositoryPort.listarPorAmbito(conjuntoId, null).stream()
                .filter(g -> g.getEstado() == EstadoGasto.APLICADO)
                .filter(g -> periodo.equals(g.getPeriodoAplicado()))
                .toList();
        BigDecimal montoGastos = gastos.stream().map(g -> nz(g.getMontoTotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new FacturacionResumen(facturas.size(), pagadas, emitidas, vencidas,
                total, pagado, pendiente, gastos.size(), montoGastos);
    }

    private BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
