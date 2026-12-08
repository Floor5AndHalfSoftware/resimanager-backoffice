package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.FacturaLinea;
import com.resimanager.backoffice.domain.port.in.FacturacionUseCase;
import com.resimanager.backoffice.domain.port.in.PropiedadUseCase;
import com.resimanager.backoffice.service.FacturaAccesoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/facturas")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Facturas", description = "Emisión y consulta de facturas de condominio")
public class FacturaController {

    private final FacturacionUseCase facturacionUseCase;
    private final PropiedadUseCase propiedadUseCase;
    private final FacturaAccesoService facturaAccesoService;

    @Operation(summary = "Listar facturas por conjunto y período")
    @GetMapping
    public ResponseEntity<List<FacturaDTO>> listar(@RequestParam @NotNull Integer conjuntoId,
                                                   @RequestParam(required = false) String periodo) {
        List<Factura> facturas;
        if (facturaAccesoService.esPropietario()) {
            facturas = facturaAccesoService.misPropiedadIds().stream()
                    .flatMap(id -> facturacionUseCase.listarPorPropiedad(id).stream())
                    .filter(f -> periodo == null || periodo.isBlank() || periodo.equals(f.getPeriodo()))
                    .toList();
        } else {
            facturas = (periodo != null && !periodo.isBlank())
                    ? facturacionUseCase.listarPorConjuntoYPeriodo(conjuntoId, periodo)
                    : facturacionUseCase.listarPorConjunto(conjuntoId);
        }
        return ResponseEntity.ok(facturas.stream().map(this::toResumen).toList());
    }

    @Operation(summary = "Listar mis facturas (propietario)")
    @GetMapping("/mias")
    public ResponseEntity<List<FacturaDTO>> misFacturas() {
        List<Factura> facturas = facturaAccesoService.misPropiedadIds().stream()
                .flatMap(id -> facturacionUseCase.listarPorPropiedad(id).stream())
                .toList();
        return ResponseEntity.ok(facturas.stream().map(this::toResumen).toList());
    }

    @Operation(summary = "Obtener factura con desglose")
    @GetMapping("/{id}")
    public ResponseEntity<FacturaDTO> obtener(@PathVariable Integer id) {
        Factura factura = facturacionUseCase.obtenerFactura(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Factura no encontrada"));
        facturaAccesoService.validarAcceso(factura.getConjId(), factura.getPropiedadId());
        return ResponseEntity.ok(toDetalle(factura));
    }

    @Operation(summary = "Listar facturas de una unidad")
    @GetMapping("/propiedad/{propiedadId}")
    public ResponseEntity<List<FacturaDTO>> listarPorPropiedad(@PathVariable Integer propiedadId) {
        facturaAccesoService.validarPropiedad(propiedadId);
        return ResponseEntity.ok(facturacionUseCase.listarPorPropiedad(propiedadId).stream()
                .map(this::toResumen).toList());
    }

    @Operation(summary = "Generar facturas del período")
    @PreAuthorize("@permissionService.hasPermission('FACTURACION','INS')")
    @PostMapping("/generar")
    public ResponseEntity<List<FacturaDTO>> generar(@Valid @RequestBody GenerarRequest request,
                                                    HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<Factura> generadas = facturacionUseCase.generar(request.conjuntoId(), request.zonaId(),
                request.periodo(), request.monedaDestinoId(), auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(generadas.stream().map(this::toResumen).toList());
    }

    private FacturaDTO toResumen(Factura f) {
        return new FacturaDTO(f.getId(), f.getPropiedadId(), numeroPropiedad(f.getPropiedadId()),
                f.getConjId(), f.getPeriodo(), f.getMonedaId(), f.getTasaAplicada(),
                f.getSubtotal(), f.getTotal(), f.getEstado().name(),
                f.getFchEmision() != null ? f.getFchEmision().toString() : null, List.of());
    }

    private FacturaDTO toDetalle(Factura f) {
        List<FacturaLineaDTO> lineas = facturacionUseCase.listarLineas(f.getId()).stream()
                .map(this::toLinea).toList();
        return new FacturaDTO(f.getId(), f.getPropiedadId(), numeroPropiedad(f.getPropiedadId()),
                f.getConjId(), f.getPeriodo(), f.getMonedaId(), f.getTasaAplicada(),
                f.getSubtotal(), f.getTotal(), f.getEstado().name(),
                f.getFchEmision() != null ? f.getFchEmision().toString() : null, lineas);
    }

    private FacturaLineaDTO toLinea(FacturaLinea l) {
        return new FacturaLineaDTO(l.getConcepto().name(), l.getDescripcion(), l.getMonto(), l.getGastoId());
    }

    private String numeroPropiedad(Integer propiedadId) {
        return propiedadUseCase.obtenerPropiedad(propiedadId)
                .map(p -> p.getPpNumero()).orElse(null);
    }

    public record FacturaDTO(Integer id, Integer propiedadId, String propiedadNumero, Integer conjuntoId,
                             String periodo, Integer monedaId, BigDecimal tasaAplicada,
                             BigDecimal subtotal, BigDecimal total, String estado, String fechaEmision,
                             List<FacturaLineaDTO> lineas) {
    }

    public record FacturaLineaDTO(String concepto, String descripcion, BigDecimal monto, Integer gastoId) {
    }

    public record GenerarRequest(
            @NotNull Integer conjuntoId,
            Integer zonaId,
            @NotBlank String periodo,
            Integer monedaDestinoId
    ) {
    }
}
