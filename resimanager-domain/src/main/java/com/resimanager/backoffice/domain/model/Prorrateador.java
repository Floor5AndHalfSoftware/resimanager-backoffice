package com.resimanager.backoffice.domain.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Servicio de dominio: prorrateo de un monto entre unidades por coeficiente.
 */
public interface Prorrateador {

    List<Fraccion> prorratear(BigDecimal montoTotal, List<Propiedad> unidades);

    record Fraccion(Integer propiedadId, BigDecimal monto) {
    }
}
