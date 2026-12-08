package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de gastos extras.
 */
public interface GastoExtraRepositoryPort {

    GastoExtra guardar(GastoExtra gasto);

    Optional<GastoExtra> buscarPorId(Integer id);

    List<GastoExtra> listarPorAmbito(Integer conjuntoId, Integer zonaId);

    List<GastoExtra> listarPorEstado(Integer conjuntoId, EstadoGasto estado);
}
