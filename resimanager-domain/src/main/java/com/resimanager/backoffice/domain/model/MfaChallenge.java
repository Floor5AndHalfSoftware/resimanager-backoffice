package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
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
 * Desafio temporal de MFA. Solo se persiste el hash del token opaco.
 */
@Getter
@Setter
@Entity
@Table(name = "\"MfaChallenge\"")
public class MfaChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mch_id", nullable = false)
    private Integer id;

    @Size(max = 64)
    @NotNull
    @Column(name = "mch_token_hash", nullable = false, length = 64)
    private String tokenHash;

    @NotNull
    @Column(name = "mch_per_id", nullable = false)
    private Integer personaId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "mch_tipo", nullable = false, length = 20)
    private MfaChallengeTipo tipo;

    @NotNull
    @Column(name = "mch_expira", nullable = false)
    private OffsetDateTime expira;

    @NotNull
    @Column(name = "mch_intentos", nullable = false)
    private Integer intentos;

    @Size(max = 1)
    @NotNull
    @Column(name = "mch_consumido", nullable = false, length = 1)
    private String consumido;

    @NotNull
    @Column(name = "mch_fch_crea", nullable = false)
    private OffsetDateTime fchCrea;

    public boolean estaConsumido() {
        return "S".equals(consumido);
    }
}
