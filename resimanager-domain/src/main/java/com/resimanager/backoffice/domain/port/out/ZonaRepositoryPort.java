package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.Zona;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de persistencia de zonas estructurales.
 */
public interface ZonaRepositoryPort {

    List<Zona> listarPorConjunto(Integer conjuntoId);

    List<Zona> listarActivasPorConjunto(Integer conjuntoId);

    Optional<Zona> buscarPorId(Integer id);

    boolean existePorConjuntoYNombre(Integer conjuntoId, String nombre);

    Zona guardar(Zona zona);
}
