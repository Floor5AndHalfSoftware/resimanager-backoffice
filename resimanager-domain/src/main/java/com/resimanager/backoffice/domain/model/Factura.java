package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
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
import java.time.OffsetDateTime;

/**
 * Factura de condominio de una unidad para un periodo. Snapshot inmutable.
 */
@Getter
@Setter
@Entity
@Table(name = "\"Factura\"")
public class Factura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "facid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "fac_prop_id", nullable = false)
    private Integer propiedadId;

    @NotNull
    @Column(name = "fac_conj_id", nullable = false)
    private Integer conjId;

    @Size(max = 7)
    @NotNull
    @Column(name = "fac_periodo", nullable = false, length = 7)
    private String periodo;

    @NotNull
    @Column(name = "fac_moneda_id", nullable = false)
    private Integer monedaId;

    @NotNull
    @Column(name = "fac_tasa_aplicada", nullable = false, precision = 18, scale = 8)
    private BigDecimal tasaAplicada;

    @NotNull
    @Column(name = "fac_subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal;

    @NotNull
    @Column(name = "fac_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "fac_estado", nullable = false, length = 12)
    private EstadoFactura estado;

    @NotNull
    @Column(name = "fac_fch_emision", nullable = false)
    private OffsetDateTime fchEmision;

    @NotNull
    @Column(name = "fac_usr_crea", nullable = false)
    private Integer usrCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "fac_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "fac_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "fac_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "fac_est_mod", nullable = false, length = 40)
    private String estMod;
}
