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
import java.time.OffsetDateTime;

/**
 * Tasa de cambio vigente entre dos monedas.
 */
@Getter
@Setter
@Entity
@Table(name = "\"TasaCambio\"")
public class TasaCambio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tcaid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "tca_origen_id", nullable = false)
    private Integer origenMonedaId;

    @NotNull
    @Column(name = "tca_destino_id", nullable = false)
    private Integer destinoMonedaId;

    @NotNull
    @Column(name = "tca_tasa", nullable = false, precision = 18, scale = 8)
    private BigDecimal tasa;

    @NotNull
    @Column(name = "tca_vigencia_desde", nullable = false)
    private OffsetDateTime vigenciaDesde;

    @Column(name = "tca_vigencia_hasta")
    private OffsetDateTime vigenciaHasta;

    @Size(max = 1)
    @NotNull
    @Column(name = "tca_sts", nullable = false, length = 1)
    private String sts;

    @NotNull
    @Column(name = "tca_usr_crea", nullable = false)
    private Integer usrCrea;

    @NotNull
    @Column(name = "tca_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "tca_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "tca_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "tca_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "tca_est_mod", nullable = false, length = 40)
    private String estMod;
}
