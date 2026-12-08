package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.RegistroPropietarioCommand;
import com.resimanager.backoffice.domain.port.in.RegistroUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/registro")
@RequiredArgsConstructor
@Tag(name = "Registro", description = "Autoregistro y alta asistida de propietarios")
public class RegistroController {

    private final RegistroUseCase registroUseCase;

    @Operation(summary = "Autoregistro de propietario",
            description = "Registra un propietario sobre una unidad existente. Requiere que el condominio tenga estructura.")
    @PostMapping
    public ResponseEntity<RegistroResponse> autorregistrar(@Valid @RequestBody RegistroRequest request,
                                                           HttpServletRequest httpRequest) {
        Persona persona = registroUseCase.autorregistrar(toCommand(request), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toResponse(persona));
    }

    @Operation(summary = "Alta asistida por administrador",
            description = "Un administrador registra un propietario dentro de su ámbito.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/asistido")
    public ResponseEntity<RegistroResponse> registrarAsistido(@Valid @RequestBody RegistroRequest request,
                                                              HttpServletRequest httpRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Persona persona = registroUseCase.registrarAsistido(toCommand(request), auth.getName(),
                httpRequest.getRemoteAddr());
        return ResponseEntity.ok(toResponse(persona));
    }

    private RegistroPropietarioCommand toCommand(RegistroRequest request) {
        return new RegistroPropietarioCommand(request.conjuntoId(), request.propiedadId(),
                request.documento(), request.nombre(), request.apellido(), request.telefono(),
                request.email(), request.usuario(), request.clave(), request.porcentaje());
    }

    private RegistroResponse toResponse(Persona persona) {
        return new RegistroResponse(persona.getId(), persona.getPerDocIdent(),
                persona.getPerNombre(), persona.getPerApellido(), persona.getPerEMail(), persona.getPerUsuario());
    }

    public record RegistroRequest(
            @NotNull Integer conjuntoId,
            @NotNull Integer propiedadId,
            @NotBlank @Size(max = 20) String documento,
            @NotBlank @Size(max = 80) String nombre,
            @NotBlank @Size(max = 80) String apellido,
            @NotBlank @Size(max = 15) String telefono,
            @NotBlank @Email @Size(max = 80) String email,
            @NotBlank @Size(max = 80) String usuario,
            @NotBlank @Size(min = 8, max = 80) String clave,
            @DecimalMin("0.01") @Digits(integer = 3, fraction = 2) BigDecimal porcentaje
    ) {
    }

    public record RegistroResponse(Integer id, String documento, String nombre, String apellido,
                                   String email, String usuario) {
    }
}
