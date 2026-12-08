package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.model.enums.ConceptoLinea;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Linea de desglose de una factura.
 */
@Getter
@Setter
@Entity
@Table(name = "\"FacturaLinea\"")
public class FacturaLinea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "falid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "fal_fac_id", nullable = false)
    private Integer facturaId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "fal_concepto", nullable = false, length = 20)
    private ConceptoLinea concepto;

    @Size(max = 200)
    @Column(name = "fal_descripcion", length = 200)
    private String descripcion;

    @NotNull
    @Column(name = "fal_monto", nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(name = "fal_gasto_id")
    private Integer gastoId;
}
