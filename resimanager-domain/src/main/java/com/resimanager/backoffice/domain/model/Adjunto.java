package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.model.enums.TipoAdjunto;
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

import java.time.OffsetDateTime;

/**
 * Soporte documental de un gasto extra.
 */
@Getter
@Setter
@Entity
@Table(name = "\"Adjunto\"")
public class Adjunto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "adjid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "adj_gex_id", nullable = false)
    private Integer gastoId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "adj_tipo", nullable = false, length = 20)
    private TipoAdjunto tipo;

    @Size(max = 200)
    @NotNull
    @Column(name = "adj_nombre", nullable = false, length = 200)
    private String nombre;

    @Size(max = 100)
    @NotNull
    @Column(name = "adj_mime", nullable = false, length = 100)
    private String mime;

    @NotNull
    @Column(name = "adj_size", nullable = false)
    private Long size;

    @Size(max = 64)
    @NotNull
    @Column(name = "adj_sha256", nullable = false, length = 64)
    private String sha256;

    @Size(max = 300)
    @NotNull
    @Column(name = "adj_ruta", nullable = false, length = 300)
    private String ruta;

    @NotNull
    @Column(name = "adj_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;
}
