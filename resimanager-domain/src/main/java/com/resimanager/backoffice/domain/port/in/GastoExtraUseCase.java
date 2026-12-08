package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.Adjunto;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.GastoProrrateo;
import com.resimanager.backoffice.domain.model.enums.TipoAdjunto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de gastos extras, soportes y prorrateo.
 */
public interface GastoExtraUseCase {

    List<GastoExtra> listarPorAmbito(Integer conjuntoId, Integer zonaId);

    Optional<GastoExtra> obtener(Integer id);

    List<Adjunto> listarAdjuntos(Integer gastoId);

    List<GastoProrrateo> listarProrrateos(Integer gastoId);

    GastoExtra crear(Integer conjuntoId, Integer zonaId, String descripcion, BigDecimal montoTotal,
                     Integer monedaId, LocalDate fecha, String ejecutor, String estacion);

    Adjunto agregarAdjunto(Integer gastoId, TipoAdjunto tipo, byte[] contenido,
                           String nombreOriginal, String mime, String ejecutor, String estacion);

    GastoExtra aprobar(Integer gastoId, String ejecutor, String estacion);

    List<GastoProrrateo> aplicar(Integer gastoId, String periodo, String ejecutor, String estacion);

    GastoExtra anular(Integer gastoId, String motivo, String ejecutor, String estacion);
}
