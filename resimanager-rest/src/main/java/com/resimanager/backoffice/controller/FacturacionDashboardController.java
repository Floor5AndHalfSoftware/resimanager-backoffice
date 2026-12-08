package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.FacturacionResumen;
import com.resimanager.backoffice.domain.port.in.FacturacionDashboardUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/dashboard/facturacion")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Dashboard", description = "Panel de facturación")
public class FacturacionDashboardController {

    private final FacturacionDashboardUseCase facturacionDashboardUseCase;

    @Operation(summary = "Resumen de facturación por ámbito y período")
    @GetMapping
    public ResponseEntity<ResumenDTO> resumen(@RequestParam @NotNull Integer conjuntoId,
                                              @RequestParam @NotNull String periodo) {
        FacturacionResumen r = facturacionDashboardUseCase.obtenerResumen(conjuntoId, periodo);
        return ResponseEntity.ok(new ResumenDTO(r.totalFacturas(), r.pagadas(), r.emitidas(), r.vencidas(),
                r.montoTotal(), r.montoPagado(), r.montoPendiente(), r.gastosAplicados(), r.montoGastos()));
    }

    public record ResumenDTO(long totalFacturas, long pagadas, long emitidas, long vencidas,
                             BigDecimal montoTotal, BigDecimal montoPagado, BigDecimal montoPendiente,
                             long gastosAplicados, BigDecimal montoGastos) {
    }
}
