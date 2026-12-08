package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.Adjunto;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de adjuntos de gastos.
 */
public interface AdjuntoRepositoryPort {

    Adjunto guardar(Adjunto adjunto);

    List<Adjunto> listarPorGasto(Integer gastoId);

    Optional<Adjunto> buscarPorId(Integer id);
}
