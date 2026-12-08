package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.model.TasaCambio;
import com.resimanager.backoffice.domain.port.in.MonedaUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/catalogos")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Catalogos", description = "Monedas y tasas de cambio")
public class CatalogoController {

    private final MonedaUseCase monedaUseCase;

    @Operation(summary = "Listar monedas activas")
    @GetMapping("/monedas")
    public ResponseEntity<List<MonedaDTO>> listarMonedas() {
        return ResponseEntity.ok(monedaUseCase.listarMonedas().stream().map(this::toDTO).toList());
    }

    @Operation(summary = "Crear moneda")
    @PostMapping("/monedas")
    public ResponseEntity<MonedaDTO> crearMoneda(@Valid @RequestBody CreateMonedaRequest request,
                                                 HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Moneda moneda = monedaUseCase.crearMoneda(request.codIso(), request.nombre(), request.simbolo(),
                request.tipo(), auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(moneda));
    }

    @Operation(summary = "Listar tasas de cambio")
    @GetMapping("/tasas")
    public ResponseEntity<List<TasaCambioDTO>> listarTasas() {
        return ResponseEntity.ok(monedaUseCase.listarTasas().stream().map(this::toDTO).toList());
    }

    @Operation(summary = "Registrar tasa de cambio")
    @PostMapping("/tasas")
    public ResponseEntity<TasaCambioDTO> registrarTasa(@Valid @RequestBody CreateTasaRequest request,
                                                       HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        TasaCambio tasa = monedaUseCase.registrarTasa(request.origenMonedaId(), request.destinoMonedaId(),
                request.tasa(), request.vigenciaDesde(), request.vigenciaHasta(),
                auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(tasa));
    }

    @Operation(summary = "Resolver tasa vigente")
    @GetMapping("/tasas/resolver")
    public ResponseEntity<BigDecimal> resolverTasa(@RequestParam Integer origen,
                                                   @RequestParam Integer destino,
                                                   @RequestParam(required = false) String fecha) {
        OffsetDateTime momento = (fecha != null && !fecha.isBlank())
                ? OffsetDateTime.parse(fecha) : OffsetDateTime.now();
        return ResponseEntity.ok(monedaUseCase.resolverTasa(origen, destino, momento));
    }

    private MonedaDTO toDTO(Moneda m) {
        return new MonedaDTO(m.getId(), m.getCodIso(), m.getNombre(), m.getSimbolo(), m.getTipo(), m.getSts());
    }

    private TasaCambioDTO toDTO(TasaCambio t) {
        return new TasaCambioDTO(t.getId(), t.getOrigenMonedaId(), t.getDestinoMonedaId(), t.getTasa(),
                t.getVigenciaDesde().toString(),
                t.getVigenciaHasta() != null ? t.getVigenciaHasta().toString() : null,
                t.getSts());
    }

    public record MonedaDTO(Integer id, String codIso, String nombre, String simbolo, String tipo, String estatus) {
    }

    public record TasaCambioDTO(Integer id, Integer origenMonedaId, Integer destinoMonedaId, BigDecimal tasa,
                                String vigenciaDesde, String vigenciaHasta, String estatus) {
    }

    public record CreateMonedaRequest(
            @NotBlank @Size(max = 10) String codIso,
            @NotBlank @Size(max = 80) String nombre,
            @NotBlank @Size(max = 10) String simbolo,
            @Size(max = 1) String tipo
    ) {
    }

    public record CreateTasaRequest(
            @NotNull Integer origenMonedaId,
            @NotNull Integer destinoMonedaId,
            @NotNull BigDecimal tasa,
            @NotNull OffsetDateTime vigenciaDesde,
            OffsetDateTime vigenciaHasta
    ) {
    }
}
