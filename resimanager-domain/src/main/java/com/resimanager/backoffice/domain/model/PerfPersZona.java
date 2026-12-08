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

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Asignacion de perfil a una persona en el ambito de una zona.
 */
@Getter
@Setter
@Entity
@Table(name = "\"PerfPersZona\"")
public class PerfPersZona {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pzid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "pz_per_id", nullable = false)
    private Integer personaId;

    @NotNull
    @Column(name = "pz_zon_id", nullable = false)
    private Integer zonaId;

    @NotNull
    @Column(name = "pz_prf_id", nullable = false)
    private Integer perfilId;

    @NotNull
    @Column(name = "pz_desde", nullable = false)
    private LocalDate desde;

    @Column(name = "pz_hasta")
    private LocalDate hasta;

    @Size(max = 1)
    @NotNull
    @Column(name = "pz_sts", nullable = false, length = 1)
    private String sts;

    @NotNull
    @Column(name = "pz_usr_crea", nullable = false)
    private Integer usrCrea;

    @NotNull
    @Column(name = "pz_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "pz_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "pz_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "pz_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "pz_est_mod", nullable = false, length = 40)
    private String estMod;
}
