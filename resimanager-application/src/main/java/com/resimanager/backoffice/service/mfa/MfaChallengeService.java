package com.resimanager.backoffice.service.mfa;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.MfaChallenge;
import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
import com.resimanager.backoffice.domain.port.out.MfaChallengeRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class MfaChallengeService {

    private final MfaChallengeRepositoryPort mfaChallengeRepositoryPort;
    private final MfaSettings mfaSettings;

    @Transactional
    public String crear(Integer personaId, MfaChallengeTipo tipo) {
        String token = MfaTokens.randomToken();
        MfaChallenge challenge = new MfaChallenge();
        challenge.setTokenHash(MfaTokens.sha256Hex(token));
        challenge.setPersonaId(personaId);
        challenge.setTipo(tipo);
        challenge.setExpira(OffsetDateTime.now().plusMinutes(mfaSettings.challengeTtlMinutes()));
        challenge.setIntentos(0);
        challenge.setConsumido("N");
        challenge.setFchCrea(OffsetDateTime.now());
        mfaChallengeRepositoryPort.guardar(challenge);
        return token;
    }

    @Transactional
    public MfaChallenge buscarActivo(String token, MfaChallengeTipo tipo) {
        if (token == null || token.isBlank()) {
            throw new DomainException("Desafío MFA requerido");
        }
        MfaChallenge challenge = mfaChallengeRepositoryPort.buscarPorHash(MfaTokens.sha256Hex(token))
                .orElseThrow(() -> new DomainException("Desafío MFA inválido o expirado"));
        if (challenge.estaConsumido()
                || challenge.getTipo() != tipo
                || OffsetDateTime.now().isAfter(challenge.getExpira())) {
            throw new DomainException("Desafío MFA inválido o expirado");
        }
        return challenge;
    }

    @Transactional
    public void consumir(MfaChallenge challenge) {
        challenge.setConsumido("S");
        mfaChallengeRepositoryPort.guardar(challenge);
    }

    @Transactional
    public void registrarFallo(MfaChallenge challenge) {
        challenge.setIntentos(challenge.getIntentos() + 1);
        if (challenge.getIntentos() >= mfaSettings.maxAttempts()) {
            challenge.setConsumido("S");
        }
        mfaChallengeRepositoryPort.guardar(challenge);
        if (challenge.estaConsumido()) {
            throw new DomainException("Demasiados intentos MFA; vuelve a iniciar sesión");
        }
    }
}
