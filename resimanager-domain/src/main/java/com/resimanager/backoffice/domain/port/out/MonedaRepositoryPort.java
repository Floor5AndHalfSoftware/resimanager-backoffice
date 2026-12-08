package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.Moneda;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida del catalogo de monedas.
 */
public interface MonedaRepositoryPort {

    List<Moneda> listarActivas();

    Optional<Moneda> buscarPorId(Integer id);

    Optional<Moneda> buscarPorCodigo(String codIso);

    Moneda guardar(Moneda moneda);
}
