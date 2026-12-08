package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.FacturaLinea;

import java.util.List;

/**
 * Puerto de salida de lineas de factura.
 */
public interface FacturaLineaRepositoryPort {

    FacturaLinea guardar(FacturaLinea linea);

    List<FacturaLinea> listarPorFactura(Integer facturaId);
}
