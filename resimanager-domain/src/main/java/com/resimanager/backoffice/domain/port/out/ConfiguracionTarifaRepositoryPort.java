package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de configuraciones de tarifa.
 */
public interface ConfiguracionTarifaRepositoryPort {

    Optional<ConfiguracionTarifa> buscarPorId(Integer id);

    List<ConfiguracionTarifa> listarPorConjunto(Integer conjuntoId);

    List<ConfiguracionTarifa> listarPorAmbito(Integer conjuntoId, Integer zonaId);

    Optional<ConfiguracionTarifa> buscarVigente(Integer conjuntoId, Integer zonaId, LocalDate fecha);

    ConfiguracionTarifa guardar(ConfiguracionTarifa tarifa);
}
