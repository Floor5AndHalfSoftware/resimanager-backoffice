package com.resimanager.backoffice.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Fraccion de un gasto extra asignada a una unidad.
 */
@Getter
@Setter
@Entity
@Table(name = "\"GastoProrrateo\"")
public class GastoProrrateo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "gprid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "gpr_gex_id", nullable = false)
    private Integer gastoId;

    @NotNull
    @Column(name = "gpr_prop_id", nullable = false)
    private Integer propiedadId;

    @NotNull
    @Column(name = "gpr_monto", nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;
}
