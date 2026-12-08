package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.model.ResultadoPaginado;
import com.resimanager.backoffice.domain.model.enums.Estatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de gestión de propietarios (persona - unidad - porcentaje).
 */
public interface PropietarioUseCase {

    ResultadoPaginado<Propietario> obtenerPropietarios(Estatus estatus, Integer conjuntoId,
                                                       String busqueda, int pagina, int limite);

    Optional<Propietario> obtenerPropietario(Integer id);

    List<Propietario> obtenerPorPropiedad(Integer propiedadId);

    Propietario crearPropietario(Integer conjId, Integer perId, Integer propiedadId, BigDecimal pct,
                                 LocalDate fchDesde, LocalDate fchHasta,
                                 String ejecutor, String estacion);

    Propietario actualizarPropietario(Integer id, Integer propiedadId, BigDecimal pct,
                                      LocalDate fchDesde, LocalDate fchHasta, Estatus estatus,
                                      String ejecutor, String estacion);

    void inactivarPropietario(Integer id, String ejecutor, String estacion);
}
