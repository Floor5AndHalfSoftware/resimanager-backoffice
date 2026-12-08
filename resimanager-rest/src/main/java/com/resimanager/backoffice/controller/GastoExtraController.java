package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.Adjunto;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.GastoProrrateo;
import com.resimanager.backoffice.domain.model.enums.TipoAdjunto;
import com.resimanager.backoffice.domain.port.in.GastoExtraUseCase;
import com.resimanager.backoffice.domain.port.out.FileStoragePort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/gastos")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Gastos extrac", description = "Gastos extras, soportes y prorrateo")
public class GastoExtraController {

    private final GastoExtraUseCase gastoExtraUseCase;
    private final FileStoragePort fileStoragePort;

    @Operation(summary = "Listar gastos por ámbito")
    @GetMapping
    public ResponseEntity<List<GastoDTO>> listar(@RequestParam @NotNull Integer conjuntoId,
                                                 @RequestParam(required = false) Integer zonaId) {
        return ResponseEntity.ok(gastoExtraUseCase.listarPorAmbito(conjuntoId, zonaId).stream()
                .map(this::toDTO).toList());
    }

    @Operation(summary = "Obtener gasto con soportes y prorrateo")
    @GetMapping("/{id}")
    public ResponseEntity<GastoDetalleDTO> obtener(@PathVariable Integer id) {
        GastoExtra gasto = gastoExtraUseCase.obtener(id).orElse(null);
        if (gasto == null) {
            return ResponseEntity.notFound().build();
        }
        List<AdjuntoDTO> adjuntos = gastoExtraUseCase.listarAdjuntos(id).stream().map(this::toAdjunto).toList();
        List<ProrrateoDTO> prorrateos = gastoExtraUseCase.listarProrrateos(id).stream()
                .map(p -> new ProrrateoDTO(p.getPropiedadId(), p.getMonto())).toList();
        return ResponseEntity.ok(new GastoDetalleDTO(toDTO(gasto), adjuntos, prorrateos));
    }

    @Operation(summary = "Crear gasto extra")
    @PreAuthorize("@permissionService.hasPermission('FACTURACION','INS')")
    @PostMapping
    public ResponseEntity<GastoDTO> crear(@Valid @RequestBody CreateGastoRequest request,
                                          HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        GastoExtra gasto = gastoExtraUseCase.crear(request.conjuntoId(), request.zonaId(),
                request.descripcion(), request.montoTotal(), request.monedaId(), request.fecha(),
                auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toDTO(gasto));
    }

    @Operation(summary = "Adjuntar soporte (daño, factura, presupuesto)")
    @PreAuthorize("@permissionService.hasPermission('FACTURACION','MOD')")
    @PostMapping("/{id}/adjuntos")
    public ResponseEntity<AdjuntoDTO> adjuntar(@PathVariable Integer id,
                                               @RequestParam TipoAdjunto tipo,
                                               @RequestParam("file") MultipartFile file,
                                               HttpServletRequest httpRequest) throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Adjunto adjunto = gastoExtraUseCase.agregarAdjunto(id, tipo, file.getBytes(),
                file.getOriginalFilename(), file.getContentType(), auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toAdjunto(adjunto));
    }

    @Operation(summary = "Descargar un soporte")
    @GetMapping("/{id}/adjuntos/{adjuntoId}")
    public ResponseEntity<byte[]> descargar(@PathVariable Integer id, @PathVariable Integer adjuntoId) {
        Adjunto adjunto = gastoExtraUseCase.listarAdjuntos(id).stream()
                .filter(a -> a.getId().equals(adjuntoId)).findFirst()
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Adjunto no encontrado"));
        byte[] contenido = fileStoragePort.leer(adjunto.getRuta());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + adjunto.getNombre() + "\"")
                .contentType(MediaType.parseMediaType(adjunto.getMime()))
                .body(contenido);
    }

    @Operation(summary = "Aprobar gasto")
    @PreAuthorize("@permissionService.hasPermission('FACTURACION','MOD')")
    @PostMapping("/{id}/aprobar")
    public ResponseEntity<GastoDTO> aprobar(@PathVariable Integer id, HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return ResponseEntity.ok(toDTO(gastoExtraUseCase.aprobar(id, auth.getName(), httpRequest.getRemoteAddr())));
    }

    @Operation(summary = "Aplicar gasto (prorrateo)")
    @PreAuthorize("@permissionService.hasPermission('FACTURACION','MOD')")
    @PostMapping("/{id}/aplicar")
    public ResponseEntity<List<ProrrateoDTO>> aplicar(@PathVariable Integer id,
                                                      @Valid @RequestBody AplicarRequest request,
                                                      HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        List<GastoProrrateo> resultado = gastoExtraUseCase.aplicar(id, request.periodo(),
                auth.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(resultado.stream()
                .map(p -> new ProrrateoDTO(p.getPropiedadId(), p.getMonto())).toList());
    }

    @Operation(summary = "Anular gasto")
    @PreAuthorize("@permissionService.hasPermission('FACTURACION','EL')")
    @PostMapping("/{id}/anular")
    public ResponseEntity<GastoDTO> anular(@PathVariable Integer id,
                                           @Valid @RequestBody AnularRequest request,
                                           HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return ResponseEntity.ok(toDTO(gastoExtraUseCase.anular(id, request.motivo(),
                auth.getName(), httpRequest.getRemoteAddr())));
    }

    private GastoDTO toDTO(GastoExtra g) {
        return new GastoDTO(g.getId(), g.getConjId(), g.getZonId(), g.getDescripcion(),
                g.getMontoTotal(), g.getMonedaId(), g.getFecha() != null ? g.getFecha().toString() : null,
                g.getEstado().name(), g.getPeriodoAplicado(), g.getMotivoAnulacion());
    }

    private AdjuntoDTO toAdjunto(Adjunto a) {
        return new AdjuntoDTO(a.getId(), a.getTipo().name(), a.getNombre(), a.getMime(), a.getSize(), a.getSha256());
    }

    public record GastoDTO(Integer id, Integer conjuntoId, Integer zonaId, String descripcion,
                           BigDecimal montoTotal, Integer monedaId, String fecha, String estado,
                           String periodoAplicado, String motivoAnulacion) {
    }

    public record AdjuntoDTO(Integer id, String tipo, String nombre, String mime, Long size, String sha256) {
    }

    public record GastoDetalleDTO(GastoDTO gasto, List<AdjuntoDTO> adjuntos, List<ProrrateoDTO> prorrateos) {
    }

    public record ProrrateoDTO(Integer propiedadId, BigDecimal monto) {
    }

    public record CreateGastoRequest(
            @NotNull Integer conjuntoId,
            Integer zonaId,
            @NotBlank @Size(max = 200) String descripcion,
            @NotNull @DecimalMin("0.01") BigDecimal montoTotal,
            @NotNull Integer monedaId,
            LocalDate fecha
    ) {
    }

    public record AplicarRequest(@NotBlank String periodo) {
    }

    public record AnularRequest(@NotBlank @Size(max = 200) String motivo) {
    }
}
