package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.MfaUsuario;

import java.util.Optional;

/**
 * Puerto de salida de la configuracion MFA por persona.
 */
public interface MfaUsuarioRepositoryPort {

    Optional<MfaUsuario> buscarPorPersonaId(Integer personaId);

    MfaUsuario guardar(MfaUsuario configuracion);
}
