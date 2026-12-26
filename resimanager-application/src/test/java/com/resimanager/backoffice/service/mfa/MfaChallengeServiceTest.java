package com.resimanager.backoffice.service.mfa;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.MfaChallenge;
import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
import com.resimanager.backoffice.domain.port.out.MfaChallengeRepositoryPort;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MfaChallengeServiceTest {

    static class FakeRepo implements MfaChallengeRepositoryPort {
        private final Map<String, MfaChallenge> porHash = new HashMap<>();
        private int seq = 0;

        @Override
        public MfaChallenge guardar(MfaChallenge challenge) {
            if (challenge.getId() == null) challenge.setId(++seq);
            porHash.put(challenge.getTokenHash(), challenge);
            return challenge;
        }

        @Override
        public Optional<MfaChallenge> buscarPorHash(String tokenHash) {
            return Optional.ofNullable(porHash.get(tokenHash));
        }

        @Override
        public void eliminarExpirados(OffsetDateTime ahora) {
        }
    }

    private final FakeRepo repo = new FakeRepo();
    private final MfaSettings settings = new MfaSettings("1,2,3", 30, 5, 5, 15, "ResiManager");
    private final MfaChallengeService service = new MfaChallengeService(repo, settings);

    @Test
    void creaYConsumeDesafio() {
        String token = service.crear(1, MfaChallengeTipo.LOGIN);
        MfaChallenge challenge = service.buscarActivo(token, MfaChallengeTipo.LOGIN);
        assertThat(challenge.getPersonaId()).isEqualTo(1);

        service.consumir(challenge);
        assertThatThrownBy(() -> service.buscarActivo(token, MfaChallengeTipo.LOGIN))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void tipoIncorrectoFalla() {
        String token = service.crear(1, MfaChallengeTipo.LOGIN);
        assertThatThrownBy(() -> service.buscarActivo(token, MfaChallengeTipo.ENROLLMENT))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void bloqueaTrasIntentos() {
        String token = service.crear(1, MfaChallengeTipo.LOGIN);
        MfaChallenge challenge = service.buscarActivo(token, MfaChallengeTipo.LOGIN);

        for (int i = 0; i < 4; i++) {
            service.registrarFallo(challenge);
        }
        assertThatThrownBy(() -> service.registrarFallo(challenge))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Demasiados intentos");
    }
}
