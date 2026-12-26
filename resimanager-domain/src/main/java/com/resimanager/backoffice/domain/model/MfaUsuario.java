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
 * Configuracion TOTP de una persona. El secreto se guarda cifrado (AES-GCM).
 */
@Getter
@Setter
@Entity
@Table(name = "\"MfaUsuario\"")
public class MfaUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mfa_id", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "mfa_per_id", nullable = false)
    private Integer personaId;

    @Size(max = 500)
    @NotNull
    @Column(name = "mfa_secreto_cifrado", nullable = false, length = 500)
    private String secretoCifrado;

    @Size(max = 64)
    @NotNull
    @Column(name = "mfa_iv", nullable = false, length = 64)
    private String iv;

    @Size(max = 1)
    @NotNull
    @Column(name = "mfa_habilitado", nullable = false, length = 1)
    private String habilitado;

    @NotNull
    @Column(name = "mfa_fch_alta", nullable = false)
    private OffsetDateTime fchAlta;

    @Column(name = "mfa_fch_confirmacion")
    private OffsetDateTime fchConfirmacion;

    @Column(name = "mfa_ultimo_uso")
    private OffsetDateTime ultimoUso;

    @NotNull
    @Column(name = "mfa_intentos_fallidos", nullable = false)
    private Integer intentosFallidos;

    @Column(name = "mfa_bloqueado_hasta")
    private OffsetDateTime bloqueadoHasta;

    @NotNull
    @Column(name = "mfa_usr_crea", nullable = false)
    private Integer usrCrea;

    @NotNull
    @Column(name = "mfa_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "mfa_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "mfa_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "mfa_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "mfa_est_mod", nullable = false, length = 40)
    private String estMod;

    public boolean estaHabilitado() {
        return "S".equals(habilitado);
    }

    public boolean estaBloqueado(OffsetDateTime ahora) {
        return bloqueadoHasta != null && ahora.isBefore(bloqueadoHasta);
    }
}
