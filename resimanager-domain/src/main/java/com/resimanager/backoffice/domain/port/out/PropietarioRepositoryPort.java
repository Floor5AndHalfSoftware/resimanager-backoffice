package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.model.ResultadoPaginado;
import com.resimanager.backoffice.domain.model.enums.Estatus;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de persistencia de propietarios.
 */
public interface PropietarioRepositoryPort {

    Optional<Propietario> buscarPorId(Integer id);

    Optional<Propietario> buscarPorPropiedadYPersona(Integer propiedadId, Integer personaId);

    List<Propietario> listarPorPropiedad(Integer propiedadId);

    List<Propietario> listarPorPersona(Integer personaId);

    ResultadoPaginado<Propietario> buscarConFiltros(Estatus estatus, Integer conjuntoId,
                                                    String busqueda, int pagina, int limite);

    Propietario guardar(Propietario propietario);

    void eliminar(Integer id);

    long contarActivas();
}
