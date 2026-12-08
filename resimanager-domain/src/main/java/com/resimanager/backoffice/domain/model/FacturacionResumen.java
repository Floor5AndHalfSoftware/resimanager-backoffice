package com.resimanager.backoffice.domain.model;

import java.math.BigDecimal;

/**
 * Resumen de facturacion de un ambito y periodo.
 */
public record FacturacionResumen(
        long totalFacturas,
        long pagadas,
        long emitidas,
        long vencidas,
        BigDecimal montoTotal,
        BigDecimal montoPagado,
        BigDecimal montoPendiente,
        long gastosAplicados,
        BigDecimal montoGastos
) {
}
