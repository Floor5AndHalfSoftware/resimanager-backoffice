package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.FacturaLinea;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.ResultadoCalculo;
import com.resimanager.backoffice.domain.model.enums.ConceptoLinea;
import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.port.in.FacturacionUseCase;
import com.resimanager.backoffice.domain.port.in.MonedaUseCase;
import com.resimanager.backoffice.domain.port.in.TarifaUseCase;
import com.resimanager.backoffice.domain.port.out.FacturaLineaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.FacturaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoProrrateoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FacturacionService implements FacturacionUseCase {

    private final PropiedadRepositoryPort propiedadRepositoryPort;
    private final FacturaRepositoryPort facturaRepositoryPort;
    private final FacturaLineaRepositoryPort facturaLineaRepositoryPort;
    private final GastoProrrateoRepositoryPort gastoProrrateoRepositoryPort;
    private final GastoExtraRepositoryPort gastoExtraRepositoryPort;
    private final TarifaUseCase tarifaUseCase;
    private final CalculadoraCuotaRegistry calculadoraCuotaRegistry;
    private final MonedaUseCase monedaUseCase;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final AuditoriaService auditoriaService;

    @Override
    @Transactional
    public List<Factura> generar(Integer conjuntoId, Integer zonaId, String periodo, Integer monedaDestinoId,
                                 String ejecutor, String estacion) {
        YearMonth yearMonth = parsePeriodo(periodo);
        LocalDate fecha = yearMonth.atDay(1);

        List<Propiedad> propiedades = zonaId != null
                ? propiedadRepositoryPort.listarActivasPorZona(zonaId)
                : propiedadRepositoryPort.listarActivasPorConjunto(conjuntoId);
        if (propiedades.isEmpty()) {
            throw new DomainException("No hay unidades activas para facturar en el ámbito indicado");
        }

        Integer usuarioId = findPersonaIdByUsuario(ejecutor);
        List<Factura> generadas = new ArrayList<>();

        for (Propiedad propiedad : propiedades) {
            if (facturaRepositoryPort.buscarActivaPorPropiedadYPeriodo(propiedad.getPpid(), periodo).isPresent()) {
                throw new DomainException("Ya existe una factura activa para la unidad "
                        + propiedad.getPpNumero() + " en el período " + periodo);
            }

            ConfiguracionTarifa tarifa = tarifaUseCase.resolverPara(propiedad, fecha);
            ResultadoCalculo calculo = calculadoraCuotaRegistry.calcular(tarifa, propiedad);

            Integer monedaId = tarifa.getMonedaId();
            BigDecimal tasa = BigDecimal.ONE;
            if (monedaDestinoId != null && !monedaDestinoId.equals(monedaId)) {
                tasa = monedaUseCase.resolverTasa(monedaId, monedaDestinoId,
                        fecha.atStartOfDay().atOffset(ZoneOffset.UTC));
                monedaId = monedaDestinoId;
            }

            BigDecimal base = convertir(calculo.base(), tasa);
            BigDecimal area = convertir(calculo.area(), tasa);
            BigDecimal habitaciones = convertir(calculo.habitaciones(), tasa);
            BigDecimal plataforma = convertir(calculo.plataforma(), tasa);
            BigDecimal subtotal = base.add(area).add(habitaciones).add(plataforma);

            List<ExtraLinea> extras = extrasDelPeriodo(propiedad.getPpid(), periodo, tasa);
            BigDecimal totalExtras = extras.stream()
                    .map(ExtraLinea::monto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal total = subtotal.add(totalExtras);

            Factura factura = new Factura();
            factura.setPropiedadId(propiedad.getPpid());
            factura.setConjId(propiedad.getPpConjId());
            factura.setPeriodo(periodo);
            factura.setMonedaId(monedaId);
            factura.setTasaAplicada(tasa);
            factura.setSubtotal(subtotal);
            factura.setTotal(total);
            factura.setEstado(EstadoFactura.EMITIDA);
            factura.setFchEmision(OffsetDateTime.now());
            factura.setUsrCrea(usuarioId);
            factura.setEstCrea(estacion);
            factura.setUsrMod(usuarioId);
            factura.setFchHorMod(OffsetDateTime.now());
            factura.setEstMod(estacion);
            Factura guardada = facturaRepositoryPort.guardar(factura);

            guardarLinea(guardada.getId(), ConceptoLinea.BASE, "Cuota base", base, null);
            guardarLinea(guardada.getId(), ConceptoLinea.AREA, "Recargo por área", area, null);
            if (habitaciones.signum() > 0) {
                guardarLinea(guardada.getId(), ConceptoLinea.HABITACIONES,
                        "Recargo por habitaciones", habitaciones, null);
            }
            guardarLinea(guardada.getId(), ConceptoLinea.PLATAFORMA, "Tarifa de plataforma", plataforma, null);
            for (ExtraLinea extra : extras) {
                guardarLinea(guardada.getId(), ConceptoLinea.GASTO_EXTRA,
                        "Gasto extra: " + extra.descripcion(), extra.monto(), extra.gastoId());
            }

            auditoriaService.registrar("Factura", guardada.getId(), OperacionAuditoria.INS, usuarioId,
                    "Emisión período " + periodo + " unidad " + propiedad.getPpNumero(), estacion);
            generadas.add(guardada);
        }

        return generadas;
    }

    private List<ExtraLinea> extrasDelPeriodo(Integer propiedadId, String periodo, BigDecimal tasa) {
        List<ExtraLinea> extras = new ArrayList<>();
        for (var prorrateo : gastoProrrateoRepositoryPort.listarPorPropiedad(propiedadId)) {
            Optional<GastoExtra> gastoOpt = gastoExtraRepositoryPort.buscarPorId(prorrateo.getGastoId());
            if (gastoOpt.isEmpty()) continue;
            GastoExtra gasto = gastoOpt.get();
            if (gasto.getEstado() != EstadoGasto.APLICADO) continue;
            if (gasto.getPeriodoAplicado() == null || !gasto.getPeriodoAplicado().equals(periodo)) continue;
            extras.add(new ExtraLinea(gasto.getId(), gasto.getDescripcion(),
                    convertir(prorrateo.getMonto(), tasa)));
        }
        return extras;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Factura> obtenerFactura(Integer id) {
        return facturaRepositoryPort.buscarPorId(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Factura> listarPorConjuntoYPeriodo(Integer conjuntoId, String periodo) {
        return facturaRepositoryPort.listarPorConjuntoYPeriodo(conjuntoId, periodo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Factura> listarPorConjunto(Integer conjuntoId) {
        return facturaRepositoryPort.listarPorConjunto(conjuntoId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Factura> listarPorPropiedad(Integer propiedadId) {
        return facturaRepositoryPort.listarPorPropiedad(propiedadId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacturaLinea> listarLineas(Integer facturaId) {
        return facturaLineaRepositoryPort.listarPorFactura(facturaId);
    }

    private void guardarLinea(Integer facturaId, ConceptoLinea concepto, String descripcion,
                              BigDecimal monto, Integer gastoId) {
        FacturaLinea linea = new FacturaLinea();
        linea.setFacturaId(facturaId);
        linea.setConcepto(concepto);
        linea.setDescripcion(descripcion);
        linea.setMonto(monto);
        linea.setGastoId(gastoId);
        facturaLineaRepositoryPort.guardar(linea);
    }

    private BigDecimal convertir(BigDecimal monto, BigDecimal tasa) {
        return monto.multiply(tasa).setScale(2, RoundingMode.HALF_UP);
    }

    private YearMonth parsePeriodo(String periodo) {
        try {
            return YearMonth.parse(periodo);
        } catch (Exception e) {
            throw new DomainException("Período inválido; use el formato YYYY-MM");
        }
    }

    private Integer findPersonaIdByUsuario(String username) {
        return personaRepositoryPort.buscarPorUsuario(username)
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + username));
    }

    private record ExtraLinea(Integer gastoId, String descripcion, BigDecimal monto) {
    }
}
