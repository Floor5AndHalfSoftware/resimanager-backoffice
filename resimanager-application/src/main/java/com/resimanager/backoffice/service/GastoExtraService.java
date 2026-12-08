package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Adjunto;
import com.resimanager.backoffice.domain.model.ArchivoAlmacenado;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.GastoProrrateo;
import com.resimanager.backoffice.domain.model.Prorrateador;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.model.enums.TipoAdjunto;
import com.resimanager.backoffice.domain.port.in.GastoExtraUseCase;
import com.resimanager.backoffice.domain.port.out.AdjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.FileStoragePort;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoProrrateoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GastoExtraService implements GastoExtraUseCase {

    private final GastoExtraRepositoryPort gastoExtraRepositoryPort;
    private final GastoProrrateoRepositoryPort gastoProrrateoRepositoryPort;
    private final AdjuntoRepositoryPort adjuntoRepositoryPort;
    private final PropiedadRepositoryPort propiedadRepositoryPort;
    private final MonedaRepositoryPort monedaRepositoryPort;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final FileStoragePort fileStoragePort;
    private final Prorrateador prorrateador;
    private final AuditoriaService auditoriaService;

    @Override
    @Transactional(readOnly = true)
    public List<GastoExtra> listarPorAmbito(Integer conjuntoId, Integer zonaId) {
        return gastoExtraRepositoryPort.listarPorAmbito(conjuntoId, zonaId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GastoExtra> obtener(Integer id) {
        return gastoExtraRepositoryPort.buscarPorId(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Adjunto> listarAdjuntos(Integer gastoId) {
        return adjuntoRepositoryPort.listarPorGasto(gastoId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GastoProrrateo> listarProrrateos(Integer gastoId) {
        return gastoProrrateoRepositoryPort.listarPorGasto(gastoId);
    }

    @Override
    @Transactional
    public GastoExtra crear(Integer conjuntoId, Integer zonaId, String descripcion, BigDecimal montoTotal,
                            Integer monedaId, LocalDate fecha, String ejecutor, String estacion) {
        if (descripcion == null || descripcion.isBlank()) {
            throw new DomainException("La descripción del gasto es obligatoria");
        }
        if (montoTotal == null || montoTotal.signum() <= 0) {
            throw new DomainException("El monto total debe ser mayor a cero");
        }
        monedaRepositoryPort.buscarPorId(monedaId)
                .orElseThrow(() -> new DomainException("Moneda no encontrada con ID: " + monedaId));
        Integer usuarioId = findPersonaIdByUsuario(ejecutor);

        GastoExtra gasto = new GastoExtra();
        gasto.setConjId(conjuntoId);
        gasto.setZonId(zonaId);
        gasto.setDescripcion(descripcion.trim());
        gasto.setMontoTotal(montoTotal);
        gasto.setMonedaId(monedaId);
        gasto.setFecha(fecha != null ? fecha : LocalDate.now());
        gasto.setEstado(EstadoGasto.BORRADOR);
        gasto.setUsrCrea(usuarioId);
        gasto.setFchHorCrea(OffsetDateTime.now());
        gasto.setEstCrea(estacion);
        gasto.setUsrMod(usuarioId);
        gasto.setFchHorMod(OffsetDateTime.now());
        gasto.setEstMod(estacion);
        GastoExtra guardado = gastoExtraRepositoryPort.guardar(gasto);
        auditoriaService.registrar("GastoExtra", guardado.getId(), OperacionAuditoria.INS, usuarioId,
                "Alta de gasto extra", estacion);
        return guardado;
    }

    @Override
    @Transactional
    public Adjunto agregarAdjunto(Integer gastoId, TipoAdjunto tipo, byte[] contenido,
                                  String nombreOriginal, String mime, String ejecutor, String estacion) {
        GastoExtra gasto = gastoExtraRepositoryPort.buscarPorId(gastoId)
                .orElseThrow(() -> new DomainException("Gasto no encontrado con ID: " + gastoId));
        if (gasto.getEstado() == EstadoGasto.APLICADO || gasto.getEstado() == EstadoGasto.ANULADO) {
            throw new DomainException("No se pueden agregar soportes a un gasto " + gasto.getEstado());
        }
        ArchivoAlmacenado archivo = fileStoragePort.guardar(contenido, nombreOriginal, mime);

        Adjunto adjunto = new Adjunto();
        adjunto.setGastoId(gastoId);
        adjunto.setTipo(tipo);
        adjunto.setNombre(nombreOriginal != null ? nombreOriginal : archivo.ruta());
        adjunto.setMime(mime);
        adjunto.setSize(archivo.size());
        adjunto.setSha256(archivo.sha256());
        adjunto.setRuta(archivo.ruta());
        adjunto.setFchHorCrea(OffsetDateTime.now());
        Adjunto guardado = adjuntoRepositoryPort.guardar(adjunto);
        auditoriaService.registrar("Adjunto", guardado.getId(), OperacionAuditoria.INS,
                findPersonaIdByUsuario(ejecutor), "Soporte " + tipo + " gasto=" + gastoId, estacion);
        return guardado;
    }

    @Override
    @Transactional
    public GastoExtra aprobar(Integer gastoId, String ejecutor, String estacion) {
        GastoExtra gasto = gastoExtraRepositoryPort.buscarPorId(gastoId)
                .orElseThrow(() -> new DomainException("Gasto no encontrado con ID: " + gastoId));
        if (gasto.getEstado() != EstadoGasto.BORRADOR) {
            throw new DomainException("Solo un gasto en BORRADOR puede aprobarse");
        }
        Set<TipoAdjunto> tipos = adjuntoRepositoryPort.listarPorGasto(gastoId).stream()
                .map(Adjunto::getTipo).collect(Collectors.toSet());
        if (!tipos.containsAll(Set.of(TipoAdjunto.DANO, TipoAdjunto.FACTURA, TipoAdjunto.PRESUPUESTO))) {
            throw new DomainException("El gasto requiere soportes de daño, factura y presupuesto para aprobarse");
        }
        gasto.transicionarA(EstadoGasto.APROBADO);
        gasto.setUsrMod(findPersonaIdByUsuario(ejecutor));
        gasto.setFchHorMod(OffsetDateTime.now());
        gasto.setEstMod(estacion);
        GastoExtra guardado = gastoExtraRepositoryPort.guardar(gasto);
        auditoriaService.registrar("GastoExtra", gastoId, OperacionAuditoria.MOD,
                findPersonaIdByUsuario(ejecutor), "Gasto aprobado", estacion);
        return guardado;
    }

    @Override
    @Transactional
    public List<GastoProrrateo> aplicar(Integer gastoId, String periodo, String ejecutor, String estacion) {
        GastoExtra gasto = gastoExtraRepositoryPort.buscarPorId(gastoId)
                .orElseThrow(() -> new DomainException("Gasto no encontrado con ID: " + gastoId));
        if (gasto.getEstado() != EstadoGasto.APROBADO) {
            throw new DomainException("Solo un gasto APROBADO puede aplicarse");
        }
        validarPeriodo(periodo);

        List<Propiedad> unidades = gasto.getZonId() != null
                ? propiedadRepositoryPort.listarActivasPorZona(gasto.getZonId())
                : propiedadRepositoryPort.listarActivasPorConjunto(gasto.getConjId());
        if (unidades.isEmpty()) {
            throw new DomainException("No hay unidades para prorratear el gasto");
        }

        List<Prorrateador.Fraccion> fracciones = prorrateador.prorratear(gasto.getMontoTotal(), unidades);
        gastoProrrateoRepositoryPort.eliminarPorGasto(gastoId);

        List<GastoProrrateo> resultado = new java.util.ArrayList<>();
        for (Prorrateador.Fraccion fraccion : fracciones) {
            GastoProrrateo prorrateo = new GastoProrrateo();
            prorrateo.setGastoId(gastoId);
            prorrateo.setPropiedadId(fraccion.propiedadId());
            prorrateo.setMonto(fraccion.monto());
            resultado.add(gastoProrrateoRepositoryPort.guardar(prorrateo));
        }

        gasto.transicionarA(EstadoGasto.APLICADO);
        gasto.setPeriodoAplicado(periodo);
        gasto.setUsrMod(findPersonaIdByUsuario(ejecutor));
        gasto.setFchHorMod(OffsetDateTime.now());
        gasto.setEstMod(estacion);
        gastoExtraRepositoryPort.guardar(gasto);
        auditoriaService.registrar("GastoExtra", gastoId, OperacionAuditoria.MOD,
                findPersonaIdByUsuario(ejecutor), "Gasto aplicado período " + periodo, estacion);
        return resultado;
    }

    @Override
    @Transactional
    public GastoExtra anular(Integer gastoId, String motivo, String ejecutor, String estacion) {
        GastoExtra gasto = gastoExtraRepositoryPort.buscarPorId(gastoId)
                .orElseThrow(() -> new DomainException("Gasto no encontrado con ID: " + gastoId));
        gasto.transicionarA(EstadoGasto.ANULADO);
        gasto.setMotivoAnulacion(motivo);
        gasto.setUsrMod(findPersonaIdByUsuario(ejecutor));
        gasto.setFchHorMod(OffsetDateTime.now());
        gasto.setEstMod(estacion);
        GastoExtra guardado = gastoExtraRepositoryPort.guardar(gasto);
        auditoriaService.registrar("GastoExtra", gastoId, OperacionAuditoria.ANI,
                findPersonaIdByUsuario(ejecutor), "Gasto anulado: " + motivo, estacion);
        return guardado;
    }

    private void validarPeriodo(String periodo) {
        try {
            YearMonth.parse(periodo);
        } catch (Exception e) {
            throw new DomainException("Período inválido; use el formato YYYY-MM");
        }
    }

    private Integer findPersonaIdByUsuario(String username) {
        return personaRepositoryPort.buscarPorUsuario(username)
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + username));
    }
}
