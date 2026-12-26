package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.MfaChallenge;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Puerto de salida de desafios MFA.
 */
public interface MfaChallengeRepositoryPort {

    MfaChallenge guardar(MfaChallenge challenge);

    Optional<MfaChallenge> buscarPorHash(String tokenHash);

    void eliminarExpirados(OffsetDateTime ahora);
}
