package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.MfaTrustedDevice;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida de dispositivos de confianza MFA.
 */
public interface MfaTrustedDeviceRepositoryPort {

    MfaTrustedDevice guardar(MfaTrustedDevice device);

    Optional<MfaTrustedDevice> buscarPorHash(String tokenHash);

    Optional<MfaTrustedDevice> buscarPorId(Integer id);

    List<MfaTrustedDevice> listarPorPersonaId(Integer personaId);

    void revocarPorPersonaId(Integer personaId);
}
