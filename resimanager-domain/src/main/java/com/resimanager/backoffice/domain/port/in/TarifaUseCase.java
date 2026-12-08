package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Propiedad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de configuracion y resolucion de tarifas.
 */
public interface TarifaUseCase {

    List<ConfiguracionTarifa> listarPorAmbito(Integer conjuntoId, Integer zonaId);

    ConfiguracionTarifa crear(Integer conjuntoId, Integer zonaId, Integer monedaId,
                              BigDecimal cuotaBase, BigDecimal factorArea, BigDecimal factorHabitacion,
                              BigDecimal tarifaPlataforma, LocalDate vigenciaDesde, LocalDate vigenciaHasta,
                              String ejecutor, String estacion);

    Optional<ConfiguracionTarifa> resolverVigente(Integer conjuntoId, Integer zonaId, LocalDate fecha);

    ConfiguracionTarifa resolverPara(Propiedad propiedad, LocalDate fecha);
}
