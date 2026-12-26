package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.MfaChallenge;
import com.resimanager.backoffice.domain.port.out.MfaChallengeRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.MfaChallengeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaMfaChallengeAdapter implements MfaChallengeRepositoryPort {

    private final MfaChallengeRepository repository;

    @Override
    public MfaChallenge guardar(MfaChallenge challenge) {
        return repository.save(challenge);
    }

    @Override
    public Optional<MfaChallenge> buscarPorHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash);
    }

    @Override
    @Transactional
    public void eliminarExpirados(OffsetDateTime ahora) {
        repository.deleteByExpiraBefore(ahora);
    }
}
