package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.PerfPersZona;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de asignaciones de perfil por zona.
 */
public interface PerfPersZonaRepositoryPort {

    List<PerfPersZona> listarActivasPorPersonaId(Integer personaId);

    List<PerfPersZona> listarActivasPorZonaId(Integer zonaId);

    Optional<PerfPersZona> buscarPorPersonaZonaPerfil(Integer personaId, Integer zonaId, Integer perfilId);

    Optional<PerfPersZona> buscarPorId(Integer id);

    PerfPersZona guardar(PerfPersZona asignacion);

    void eliminar(Integer id);
}
