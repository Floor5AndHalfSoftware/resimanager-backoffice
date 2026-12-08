package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.GastoProrrateo;

import java.util.List;

/**
 * Puerto de salida del prorrateo de gastos.
 */
public interface GastoProrrateoRepositoryPort {

    GastoProrrateo guardar(GastoProrrateo prorrateo);

    List<GastoProrrateo> listarPorGasto(Integer gastoId);

    List<GastoProrrateo> listarPorPropiedad(Integer propiedadId);

    void eliminarPorGasto(Integer gastoId);
}
