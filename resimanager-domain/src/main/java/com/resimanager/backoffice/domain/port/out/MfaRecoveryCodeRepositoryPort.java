package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.MfaRecoveryCode;

import java.util.List;

/**
 * Puerto de salida de codigos de recuperacion MFA.
 */
public interface MfaRecoveryCodeRepositoryPort {

    List<MfaRecoveryCode> listarActivosPorPersonaId(Integer personaId);

    List<MfaRecoveryCode> listarTodosPorPersonaId(Integer personaId);

    MfaRecoveryCode guardar(MfaRecoveryCode codigo);

    void eliminarPorPersonaId(Integer personaId);
}
