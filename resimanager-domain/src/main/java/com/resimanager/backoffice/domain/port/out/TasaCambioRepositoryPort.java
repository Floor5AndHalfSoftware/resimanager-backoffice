package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.TasaCambio;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de tasas de cambio.
 */
public interface TasaCambioRepositoryPort {

    List<TasaCambio> listarActivas();

    Optional<TasaCambio> buscarVigente(Integer origenMonedaId, Integer destinoMonedaId, OffsetDateTime fecha);

    TasaCambio guardar(TasaCambio tasa);
}
