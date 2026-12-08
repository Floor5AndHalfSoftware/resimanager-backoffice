package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.model.enums.TipoZona;

import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de la estructura fisica del condominio (zonas).
 */
public interface ZonaUseCase {

    List<Zona> listarPorConjunto(Integer conjuntoId);

    Optional<Zona> obtenerZona(Integer id);

    Zona crearZona(Integer conjuntoId, TipoZona tipo, String nombre, Integer pisos,
                   Integer unidadesPorPiso, Integer orden, String ejecutor, String estacion);

    Zona actualizarZona(Integer id, TipoZona tipo, String nombre, Integer pisos,
                        Integer unidadesPorPiso, Integer orden, Estatus estatus,
                        String ejecutor, String estacion);

    void inactivarZona(Integer id, String ejecutor, String estacion);
}
