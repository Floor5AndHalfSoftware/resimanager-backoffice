package com.resimanager.backoffice.dto;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record PropietarioDTO(
    Integer id,
    Integer conjId,
    Integer perId,
    String personaNombre,
    String personaApellido,
    String personaDocumento,
    Integer propiedadId,
    String propiedadNombre,
    BigDecimal porcentaje,
    String fechaDesde,
    String fechaHasta,
    String estatus
) {}
