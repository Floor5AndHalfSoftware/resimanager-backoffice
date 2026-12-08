package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.PerfPersZona;

import java.time.LocalDate;
import java.util.List;

/**
 * Casos de uso de asignacion de administradores a zonas.
 */
public interface AdministracionZonaUseCase {

    List<PerfPersZona> listarPorZona(Integer zonaId);

    List<PerfPersZona> listarPorPersona(Integer personaId);

    PerfPersZona asignar(Integer personaId, Integer zonaId, Integer perfilId,
                         LocalDate desde, LocalDate hasta, String ejecutor, String estacion);

    void remover(Integer id, String ejecutor, String estacion);
}
