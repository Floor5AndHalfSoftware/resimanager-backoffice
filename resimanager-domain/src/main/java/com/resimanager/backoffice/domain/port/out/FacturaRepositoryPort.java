package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.Factura;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de facturas.
 */
public interface FacturaRepositoryPort {

    Factura guardar(Factura factura);

    Optional<Factura> buscarPorId(Integer id);

    Optional<Factura> buscarActivaPorPropiedadYPeriodo(Integer propiedadId, String periodo);

    List<Factura> listarPorConjuntoYPeriodo(Integer conjuntoId, String periodo);

    List<Factura> listarPorConjunto(Integer conjuntoId);

    List<Factura> listarPorPropiedad(Integer propiedadId);
}
