package com.resimanager.backoffice.domain.model;

import java.math.BigDecimal;

/**
 * Datos para registrar un propietario sobre una unidad existente.
 */
public record RegistroPropietarioCommand(
        Integer conjuntoId,
        Integer propiedadId,
        String documento,
        String nombre,
        String apellido,
        String telefono,
        String email,
        String usuario,
        String clave,
        BigDecimal porcentaje
) {
}
