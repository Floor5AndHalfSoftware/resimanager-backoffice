package com.resimanager.backoffice.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Relacion persona - unidad - porcentaje de participacion.
 * Una persona puede tener varias unidades y una unidad varios propietarios.
 */
@Getter
@Setter
@Entity
@Table(name = "\"Propietario\"")
public class Propietario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ppt_reg_id", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "Ppt_ConjID", nullable = false)
    private Integer conjId;

    @NotNull
    @Column(name = "Ppt_PerID", nullable = false)
    private Integer perId;

    @NotNull
    @Column(name = "PptID", nullable = false)
    private Integer propiedadId;

    @NotNull
    @Column(name = "PptFchDesde", nullable = false)
    private LocalDate fchDesde;

    @Column(name = "PptFchHasta")
    private LocalDate fchHasta;

    @NotNull
    @Column(name = "ppt_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal pct;

    @Size(max = 1)
    @NotNull
    @Column(name = "PptSts", nullable = false, length = 1)
    private String sts;

    @NotNull
    @Column(name = "PptFchHorCrea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "PptEstCrea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "PptFchHorMod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "PptEstMod", nullable = false, length = 40)
    private String estMod;
}
