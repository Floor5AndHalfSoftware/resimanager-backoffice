package com.resimanager.backoffice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record CreateUsuarioRequest(
    @NotBlank(message = "El documento es obligatorio")
    @Size(max = 20, message = "El documento no puede exceder 20 caracteres")
    String documento,
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80, message = "El nombre no puede exceder 80 caracteres")
    String nombre,
    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 80, message = "El apellido no puede exceder 80 caracteres")
    String apellido,
    @NotBlank(message = "El teléfono es obligatorio")
    @Size(max = 15, message = "El teléfono no puede exceder 15 caracteres")
    String telefono,
    @NotBlank(message = "El email es obligatorio")
    @Email(message = "Debe ser un email válido")
    @Size(max = 80, message = "El email no puede exceder 80 caracteres")
    String email,
    @NotBlank(message = "El usuario es obligatorio")
    @Size(max = 80, message = "El usuario no puede exceder 80 caracteres")
    String usuario,
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 80, message = "La contraseña debe tener entre 8 y 80 caracteres")
    String password,
    @Pattern(regexp = "^[AI]$", message = "El estatus debe ser 'A' (Activo) o 'I' (Inactivo)")
    String estatus
) {}
