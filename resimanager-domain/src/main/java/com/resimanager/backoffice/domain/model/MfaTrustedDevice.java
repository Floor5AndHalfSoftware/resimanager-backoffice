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
 * Dispositivo de confianza que puede omitir MFA mientras no expire ni se revoque.
 */
@Getter
@Setter
@Entity
@Table(name = "\"MfaTrustedDevice\"")
public class MfaTrustedDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mtd_id", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "mtd_per_id", nullable = false)
    private Integer personaId;

    @Size(max = 64)
    @NotNull
    @Column(name = "mtd_token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Size(max = 120)
    @Column(name = "mtd_etiqueta", length = 120)
    private String etiqueta;

    @NotNull
    @Column(name = "mtd_expira", nullable = false)
    private OffsetDateTime expira;

    @Size(max = 1)
    @NotNull
    @Column(name = "mtd_revocado", nullable = false, length = 1)
    private String revocado;

    @NotNull
    @Column(name = "mtd_fch_crea", nullable = false)
    private OffsetDateTime fchCrea;

    public boolean estaVigente(OffsetDateTime ahora) {
        return !"S".equals(revocado) && ahora.isBefore(expira);
    }
}
