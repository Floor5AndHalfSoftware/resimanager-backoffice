package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.model.TasaCambio;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Casos de uso del catalogo de monedas y tasas de cambio.
 */
public interface MonedaUseCase {

    List<Moneda> listarMonedas();

    Moneda crearMoneda(String codIso, String nombre, String simbolo, String tipo,
                       String ejecutor, String estacion);

    List<TasaCambio> listarTasas();

    TasaCambio registrarTasa(Integer origenMonedaId, Integer destinoMonedaId, BigDecimal tasa,
                             OffsetDateTime vigenciaDesde, OffsetDateTime vigenciaHasta,
                             String ejecutor, String estacion);

    BigDecimal resolverTasa(Integer origenMonedaId, Integer destinoMonedaId, OffsetDateTime fecha);
}
