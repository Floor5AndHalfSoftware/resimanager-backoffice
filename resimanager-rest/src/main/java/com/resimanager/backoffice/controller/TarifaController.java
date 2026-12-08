package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.port.in.TarifaUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/tarifas")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Tarifas", description = "Configuración de cuotas por ámbito")
public class TarifaController {

    private final TarifaUseCase tarifaUseCase;

    @Operation(summary = "Listar tarifas por ámbito")
    @GetMapping
    public ResponseEntity<List<TarifaDTO>> listar(@RequestParam @NotNull Integer conjuntoId,
                                                  @RequestParam(required = false) Integer zonaId) {
        return ResponseEntity.ok(tarifaUseCase.listarPorAmbito(conjuntoId, zonaId).stream()
                .map(this::toDTO).toList());
    }

    @Operation(summary = "Crear tarifa")
    @PreAuthorize("@permissionService.hasPermission('FACTURACION','MNJ')")
    @PostMapping
    public ResponseEntity<TarifaDTO> crear(@Valid @RequestBody CreateTarifaRequest request,
                                           HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        ConfiguracionTarifa tarifa = tarifaUseCase.crear(request.conjuntoId(), request.zonaId(),
                request.monedaId(), request.cuotaBase(), request.factorArea(), request.factorHabitacion(),
                request.tarifaPlataforma(), request.vigenciaDesde(), request.vigenciaHasta(),
                auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(tarifa));
    }

    private TarifaDTO toDTO(ConfiguracionTarifa t) {
        return new TarifaDTO(t.getId(), t.getConjId(), t.getZonId(), t.getMonedaId(),
                t.getCuotaBase(), t.getFactorArea(), t.getFactorHabitacion(), t.getTarifaPlataforma(),
                t.getVigenciaDesde() != null ? t.getVigenciaDesde().toString() : null,
                t.getVigenciaHasta() != null ? t.getVigenciaHasta().toString() : null,
                t.getSts());
    }

    public record TarifaDTO(Integer id, Integer conjuntoId, Integer zonaId, Integer monedaId,
                            BigDecimal cuotaBase, BigDecimal factorArea, BigDecimal factorHabitacion,
                            BigDecimal tarifaPlataforma, String vigenciaDesde, String vigenciaHasta,
                            String estatus) {
    }

    public record CreateTarifaRequest(
            @NotNull Integer conjuntoId,
            Integer zonaId,
            @NotNull Integer monedaId,
            @NotNull @DecimalMin("0") BigDecimal cuotaBase,
            @NotNull @DecimalMin("0") BigDecimal factorArea,
            @DecimalMin("0") BigDecimal factorHabitacion,
            @NotNull @DecimalMin("0") BigDecimal tarifaPlataforma,
            @NotNull LocalDate vigenciaDesde,
            LocalDate vigenciaHasta
    ) {
    }
}
