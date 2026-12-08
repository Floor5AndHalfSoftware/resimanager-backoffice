package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.model.ResultadoPaginado;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.port.in.PropiedadUseCase;
import com.resimanager.backoffice.domain.port.in.PropietarioUseCase;
import com.resimanager.backoffice.domain.port.in.UsuarioUseCase;
import com.resimanager.backoffice.dto.PropietarioDTO;
import com.resimanager.backoffice.dto.PropietarioListResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/propietarios")
@RequiredArgsConstructor
@Validated
@Slf4j
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Propietarios", description = "Gestión de propietarios (persona - unidad - porcentaje)")
public class PropietarioController {

    private final PropietarioUseCase propietarioUseCase;
    private final PropiedadUseCase propiedadUseCase;
    private final UsuarioUseCase usuarioUseCase;

    @Operation(summary = "Listar propietarios")
    @GetMapping
    public ResponseEntity<PropietarioListResponse> listarPropietarios(
            @RequestParam(required = false) String estatus,
            @RequestParam(required = false) Integer conjuntoId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "1") @Min(1) Integer page,
            @RequestParam(required = false, defaultValue = "50") @Min(1) Integer limit
    ) {
        Estatus estatusParam = (estatus != null && !estatus.isBlank()) ? Estatus.desdeCodigo(estatus.trim()) : null;
        ResultadoPaginado<Propietario> result =
                propietarioUseCase.obtenerPropietarios(estatusParam, conjuntoId, search, page, limit);
        List<PropietarioDTO> data = result.datos().stream().map(this::toDTO).toList();
        return ResponseEntity.ok(PropietarioListResponse.builder()
                .data(data).total(result.total()).page(result.pagina()).limit(result.limite()).build());
    }

    @Operation(summary = "Obtener propietario por ID")
    @GetMapping("/{id}")
    public ResponseEntity<PropietarioDTO> getPropietario(@PathVariable Integer id) {
        Propietario propietario = propietarioUseCase.obtenerPropietario(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propietario no encontrado"));
        return ResponseEntity.ok(toDTO(propietario));
    }

    @Operation(summary = "Listar propietarios de una unidad")
    @GetMapping("/propiedad/{propiedadId}")
    public ResponseEntity<List<PropietarioDTO>> listarPorPropiedad(@PathVariable Integer propiedadId) {
        return ResponseEntity.ok(propietarioUseCase.obtenerPorPropiedad(propiedadId).stream()
                .map(this::toDTO).toList());
    }

    @Operation(summary = "Crear propietario")
    @PostMapping
    public ResponseEntity<PropietarioDTO> createPropietario(
            @Valid @RequestBody CreatePropietarioRequest request,
            HttpServletRequest httpRequest
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Propietario propietario = propietarioUseCase.crearPropietario(request.conjId(), request.perId(),
                request.propiedadId(), request.porcentaje(),
                request.fechaDesde() != null ? LocalDate.parse(request.fechaDesde()) : null,
                request.fechaHasta() != null ? LocalDate.parse(request.fechaHasta()) : null,
                auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(propietario));
    }

    @Operation(summary = "Actualizar propietario")
    @PutMapping("/{id}")
    public ResponseEntity<PropietarioDTO> updatePropietario(
            @PathVariable Integer id,
            @Valid @RequestBody UpdatePropietarioRequest request,
            HttpServletRequest httpRequest
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Estatus estatus = (request.estatus() != null && !request.estatus().isBlank())
                ? Estatus.desdeCodigo(request.estatus()) : null;
        Propietario propietario = propietarioUseCase.actualizarPropietario(id, request.propiedadId(),
                request.porcentaje(),
                request.fechaDesde() != null ? LocalDate.parse(request.fechaDesde()) : null,
                request.fechaHasta() != null ? LocalDate.parse(request.fechaHasta()) : null,
                estatus, auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(propietario));
    }

    @Operation(summary = "Inactivar propietario")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deletePropietario(
            @PathVariable Integer id,
            HttpServletRequest httpRequest
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        propietarioUseCase.inactivarPropietario(id, auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Propietario inactivado correctamente"));
    }

    private PropietarioDTO toDTO(Propietario p) {
        String nombre = null;
        String apellido = null;
        String documento = null;
        String nombrePropiedad = null;

        Optional<com.resimanager.backoffice.domain.model.Persona> persona = usuarioUseCase.obtenerUsuario(p.getPerId());
        if (persona.isPresent()) {
            nombre = persona.get().getPerNombre();
            apellido = persona.get().getPerApellido();
            documento = persona.get().getPerDocIdent();
        }
        Optional<Propiedad> prop = propiedadUseCase.obtenerPropiedad(p.getPropiedadId());
        if (prop.isPresent()) {
            nombrePropiedad = prop.get().getPpNumero();
        }

        return PropietarioDTO.builder()
                .id(p.getId())
                .conjId(p.getConjId())
                .perId(p.getPerId())
                .personaNombre(nombre)
                .personaApellido(apellido)
                .personaDocumento(documento)
                .propiedadId(p.getPropiedadId())
                .propiedadNombre(nombrePropiedad)
                .porcentaje(p.getPct())
                .fechaDesde(p.getFchDesde() != null ? p.getFchDesde().toString() : null)
                .fechaHasta(p.getFchHasta() != null ? p.getFchHasta().toString() : null)
                .estatus(p.getSts())
                .build();
    }

    public record CreatePropietarioRequest(
            @NotNull Integer conjId,
            @NotNull Integer perId,
            @NotNull Integer propiedadId,
            @DecimalMin("0.01") @Digits(integer = 3, fraction = 2) BigDecimal porcentaje,
            String fechaDesde,
            String fechaHasta
    ) {}

    public record UpdatePropietarioRequest(
            Integer propiedadId,
            @DecimalMin("0.01") @Digits(integer = 3, fraction = 2) BigDecimal porcentaje,
            String fechaDesde,
            String fechaHasta,
            @Size(min = 1, max = 1) String estatus
    ) {}
}
