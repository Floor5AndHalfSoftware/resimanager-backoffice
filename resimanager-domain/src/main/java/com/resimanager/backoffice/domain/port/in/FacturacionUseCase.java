package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.FacturaLinea;

import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de emision y consulta de facturas.
 */
public interface FacturacionUseCase {

    List<Factura> generar(Integer conjuntoId, Integer zonaId, String periodo, Integer monedaDestinoId,
                          String ejecutor, String estacion);

    Optional<Factura> obtenerFactura(Integer id);

    List<Factura> listarPorConjuntoYPeriodo(Integer conjuntoId, String periodo);

    List<Factura> listarPorConjunto(Integer conjuntoId);

    List<Factura> listarPorPropiedad(Integer propiedadId);

    List<FacturaLinea> listarLineas(Integer facturaId);
}
