package com.resimanager.backoffice.domain.model;

import java.math.BigDecimal;

/**
 * Resultado del calculo de la cuota ordinaria de una unidad.
 */
public record ResultadoCalculo(
        BigDecimal base,
        BigDecimal area,
        BigDecimal habitaciones,
        BigDecimal plataforma
) {
    public BigDecimal subtotal() {
        return base.add(area).add(habitaciones).add(plataforma);
    }
}
