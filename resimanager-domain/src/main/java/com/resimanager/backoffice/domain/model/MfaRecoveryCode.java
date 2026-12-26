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
 * Codigo de recuperacion MFA de un solo uso (hash).
 */
@Getter
@Setter
@Entity
@Table(name = "\"MfaRecoveryCode\"")
public class MfaRecoveryCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mrc_id", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "mrc_per_id", nullable = false)
    private Integer personaId;

    @Size(max = 100)
    @NotNull
    @Column(name = "mrc_code_hash", nullable = false, length = 100)
    private String codeHash;

    @Size(max = 1)
    @NotNull
    @Column(name = "mrc_usado", nullable = false, length = 1)
    private String usado;

    @Column(name = "mrc_fch_uso")
    private OffsetDateTime fchUso;

    @NotNull
    @Column(name = "mrc_fch_crea", nullable = false)
    private OffsetDateTime fchCrea;

    public boolean estaUsado() {
        return "S".equals(usado);
    }
}
