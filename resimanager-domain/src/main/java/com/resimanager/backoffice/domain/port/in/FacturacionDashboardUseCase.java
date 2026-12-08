package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.FacturacionResumen;

/**
 * Casos de uso del panel de facturacion.
 */
public interface FacturacionDashboardUseCase {

    FacturacionResumen obtenerResumen(Integer conjuntoId, String periodo);
}
