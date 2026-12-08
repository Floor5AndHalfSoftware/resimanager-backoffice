package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.domain.port.in.ZonaUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/zonas")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Zonas", description = "Estructura del condominio: torres, casas y estacionamientos")
public class ZonaController {

    private final ZonaUseCase zonaUseCase;

    @Operation(summary = "Listar zonas de un conjunto")
    @GetMapping
    public ResponseEntity<List<ZonaDTO>> listar(@RequestParam @NotNull Integer conjuntoId) {
        return ResponseEntity.ok(zonaUseCase.listarPorConjunto(conjuntoId).stream().map(this::toDTO).toList());
    }

    @Operation(summary = "Obtener zona por ID")
    @GetMapping("/{id}")
    public ResponseEntity<ZonaDTO> obtener(@PathVariable Integer id) {
        return zonaUseCase.obtenerZona(id)
                .map(z -> ResponseEntity.ok(toDTO(z)))
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear zona")
    @PostMapping
    public ResponseEntity<ZonaDTO> crear(@Valid @RequestBody CreateZonaRequest request,
                                         HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Zona zona = zonaUseCase.crearZona(request.conjuntoId(), request.tipo(), request.nombre(),
                request.pisos(), request.unidadesPorPiso(), request.orden(),
                auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(zona));
    }

    @Operation(summary = "Actualizar zona")
    @PutMapping("/{id}")
    public ResponseEntity<ZonaDTO> actualizar(@PathVariable Integer id,
                                              @Valid @RequestBody UpdateZonaRequest request,
                                              HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Estatus estatus = (request.estatus() != null && !request.estatus().isBlank())
                ? Estatus.desdeCodigo(request.estatus()) : null;
        Zona zona = zonaUseCase.actualizarZona(id, request.tipo(), request.nombre(), request.pisos(),
                request.unidadesPorPiso(), request.orden(), estatus,
                auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(zona));
    }

    @Operation(summary = "Inactivar zona")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> inactivar(@PathVariable Integer id,
                                                         HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        zonaUseCase.inactivarZona(id, auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Zona inactivada correctamente"));
    }

    private ZonaDTO toDTO(Zona z) {
        return new ZonaDTO(z.getId(), z.getConjId(), z.getTipo() != null ? z.getTipo().name() : null,
                z.getNombre(), z.getPisos(), z.getUnidadesPorPiso(), z.getOrden(), z.getSts());
    }

    public record ZonaDTO(Integer id, Integer conjuntoId, String tipo, String nombre,
                          Integer pisos, Integer unidadesPorPiso, Integer orden, String estatus) {
    }

    public record CreateZonaRequest(
            @NotNull Integer conjuntoId,
            @NotNull TipoZona tipo,
            @NotBlank @Size(max = 80) String nombre,
            @Min(1) Integer pisos,
            @Min(1) Integer unidadesPorPiso,
            Integer orden
    ) {
    }

    public record UpdateZonaRequest(
            TipoZona tipo,
            @Size(max = 80) String nombre,
            @Min(1) Integer pisos,
            @Min(1) Integer unidadesPorPiso,
            Integer orden,
            @Size(min = 1, max = 1) String estatus
    ) {
    }
}
