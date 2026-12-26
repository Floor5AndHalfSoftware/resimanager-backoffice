package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.PersConjunto;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de persistencia de la relación persona-conjunto.
 */
public interface PersConjuntoRepositoryPort {

    List<PersConjunto> listarActivasPorPersonaId(Integer personaId);

    List<PersConjunto> listarActivasPorConjuntoId(Integer conjuntoId);

    Optional<PersConjunto> buscarPorId(Integer conjuntoId, Integer personaId);

    Integer siguienteId();

    PersConjunto guardar(PersConjunto relacion);
}