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

import java.time.OffsetDateTime;

/**
 * Moneda del catalogo de facturacion multimoneda.
 */
@Getter
@Setter
@Entity
@Table(name = "\"MonedaCatalogo\"")
public class Moneda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mndid", nullable = false)
    private Integer id;

    @Size(max = 10)
    @NotNull
    @Column(name = "mnd_cod_iso", nullable = false, length = 10)
    private String codIso;

    @Size(max = 80)
    @NotNull
    @Column(name = "mnd_nombre", nullable = false, length = 80)
    private String nombre;

    @Size(max = 10)
    @NotNull
    @Column(name = "mnd_simbolo", nullable = false, length = 10)
    private String simbolo;

    @Size(max = 1)
    @NotNull
    @Column(name = "mnd_tipo", nullable = false, length = 1)
    private String tipo;

    @Size(max = 1)
    @NotNull
    @Column(name = "mnd_sts", nullable = false, length = 1)
    private String sts;

    @NotNull
    @Column(name = "mnd_usr_crea", nullable = false)
    private Integer usrCrea;

    @NotNull
    @Column(name = "mnd_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "mnd_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "mnd_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "mnd_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "mnd_est_mod", nullable = false, length = 40)
    private String estMod;
}
