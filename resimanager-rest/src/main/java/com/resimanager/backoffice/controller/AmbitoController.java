package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.PerfPersZona;
import com.resimanager.backoffice.domain.port.in.AdministracionZonaUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/ambitos")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Ambitos", description = "Asignación de administradores a torres/zonas")
public class AmbitoController {

    private final AdministracionZonaUseCase administracionZonaUseCase;

    @Operation(summary = "Listar asignaciones de una zona")
    @GetMapping("/zonas/{zonaId}")
    public ResponseEntity<List<AmbitoDTO>> listarPorZona(@PathVariable Integer zonaId) {
        return ResponseEntity.ok(administracionZonaUseCase.listarPorZona(zonaId).stream().map(this::toDTO).toList());
    }

    @Operation(summary = "Listar asignaciones de una persona")
    @GetMapping("/personas/{personaId}")
    public ResponseEntity<List<AmbitoDTO>> listarPorPersona(@PathVariable Integer personaId) {
        return ResponseEntity.ok(administracionZonaUseCase.listarPorPersona(personaId).stream().map(this::toDTO).toList());
    }

    @Operation(summary = "Asignar administrador a una zona")
    @PostMapping
    public ResponseEntity<AmbitoDTO> asignar(@Valid @RequestBody CreateAmbitoRequest request,
                                             HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        PerfPersZona asignacion = administracionZonaUseCase.asignar(
                request.personaId(), request.zonaId(), request.perfilId(),
                request.desde(), request.hasta(), auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(asignacion));
    }

    @Operation(summary = "Remover asignación de zona")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> remover(@PathVariable Integer id,
                                                       HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        administracionZonaUseCase.remover(id, auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Asignación removida correctamente"));
    }

    private AmbitoDTO toDTO(PerfPersZona p) {
        return new AmbitoDTO(p.getId(), p.getPersonaId(), p.getZonaId(), p.getPerfilId(),
                p.getDesde() != null ? p.getDesde().toString() : null,
                p.getHasta() != null ? p.getHasta().toString() : null,
                p.getSts());
    }

    public record AmbitoDTO(Integer id, Integer personaId, Integer zonaId, Integer perfilId,
                            String desde, String hasta, String estatus) {
    }

    public record CreateAmbitoRequest(
            @NotNull Integer personaId,
            @NotNull Integer zonaId,
            @NotNull Integer perfilId,
            LocalDate desde,
            LocalDate hasta
    ) {
    }
}
