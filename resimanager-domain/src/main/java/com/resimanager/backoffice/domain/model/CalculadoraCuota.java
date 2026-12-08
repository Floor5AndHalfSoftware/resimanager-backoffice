package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.model.enums.TipoUnidad;

/**
 * Estrategia de calculo de la cuota ordinaria segun el tipo de unidad.
 */
public interface CalculadoraCuota {

    boolean soporta(TipoUnidad tipo);

    ResultadoCalculo calcular(ConfiguracionTarifa tarifa, Propiedad propiedad);
}
