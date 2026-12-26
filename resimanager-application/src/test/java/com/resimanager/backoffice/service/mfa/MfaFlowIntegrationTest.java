package com.resimanager.backoffice.service.mfa;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.MfaChallenge;
import com.resimanager.backoffice.domain.model.MfaRecoveryCode;
import com.resimanager.backoffice.domain.model.MfaTrustedDevice;
import com.resimanager.backoffice.domain.model.MfaUsuario;
import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
import com.resimanager.backoffice.domain.port.out.MfaChallengeRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MfaRecoveryCodeRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MfaTrustedDeviceRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MfaUsuarioRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PasswordEncoderPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.service.AuditoriaService;
import com.resimanager.backoffice.service.ContextoService;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Flujo MFA de extremo a extremo a nivel de servicios: alta -> confirmacion ->
 * desafio de login -> verificacion TOTP -> recovery code de un solo uso.
 */
class MfaFlowIntegrationTest {

    static class Usuarios implements MfaUsuarioRepositoryPort {
        private final Map<Integer, MfaUsuario> map = new HashMap<>();

        @Override
        public Optional<MfaUsuario> buscarPorPersonaId(Integer personaId) {
            return Optional.ofNullable(map.get(personaId));
        }

        @Override
        public MfaUsuario guardar(MfaUsuario config) {
            if (config.getId() == null) config.setId(1);
            map.put(config.getPersonaId(), config);
            return config;
        }
    }

    static class Recovery implements MfaRecoveryCodeRepositoryPort {
        private final List<MfaRecoveryCode> codes = new ArrayList<>();

        @Override
        public List<MfaRecoveryCode> listarActivosPorPersonaId(Integer personaId) {
            return codes.stream().filter(c -> c.getPersonaId().equals(personaId) && !c.estaUsado()).toList();
        }

        @Override
        public List<MfaRecoveryCode> listarTodosPorPersonaId(Integer personaId) {
            return codes.stream().filter(c -> c.getPersonaId().equals(personaId)).toList();
        }

        @Override
        public MfaRecoveryCode guardar(MfaRecoveryCode codigo) {
            if (codigo.getId() == null) codigo.setId(codes.size() + 1);
            codes.add(codigo);
            return codigo;
        }

        @Override
        public void eliminarPorPersonaId(Integer personaId) {
            codes.removeIf(c -> c.getPersonaId().equals(personaId));
        }
    }

    static class Challenges implements MfaChallengeRepositoryPort {
        private final Map<String, MfaChallenge> map = new HashMap<>();

        @Override
        public MfaChallenge guardar(MfaChallenge challenge) {
            if (challenge.getId() == null) challenge.setId(map.size() + 1);
            map.put(challenge.getTokenHash(), challenge);
            return challenge;
        }

        @Override
        public Optional<MfaChallenge> buscarPorHash(String tokenHash) {
            return Optional.ofNullable(map.get(tokenHash));
        }

        @Override
        public void eliminarExpirados(OffsetDateTime ahora) {
        }
    }

    static class Devices implements MfaTrustedDeviceRepositoryPort {
        @Override
        public MfaTrustedDevice guardar(MfaTrustedDevice device) { return device; }
        @Override
        public Optional<MfaTrustedDevice> buscarPorHash(String tokenHash) { return Optional.empty(); }
        @Override
        public Optional<MfaTrustedDevice> buscarPorId(Integer id) { return Optional.empty(); }
        @Override
        public List<MfaTrustedDevice> listarPorPersonaId(Integer personaId) { return List.of(); }
        @Override
        public void revocarPorPersonaId(Integer personaId) { }
    }

    private final TotpService totp = new TotpService();
    private final MfaSettings settings = new MfaSettings("1,2,3", 30, 5, 5, 15, "ResiManager");
    private final MfaCryptoService crypto = new MfaCryptoService(
            Base64.getEncoder().encodeToString("01234567890123456789012345678901".getBytes()));
    private final MfaChallengeService challengeService = new MfaChallengeService(new Challenges(), settings);
    private final Usuarios usuarios = new Usuarios();
    private final Recovery recovery = new Recovery();
    private final PasswordEncoderPort encoder = new PasswordEncoderPort() {
        @Override
        public String codificar(String password) { return "h:" + password; }
        @Override
        public boolean coincide(String passwordCruda, String hash) { return ("h:" + passwordCruda).equals(hash); }
    };
    private final ContextoService contextoService = mock(ContextoService.class);
    private final MfaService service = new MfaService(usuarios, recovery, new Devices(),
            challengeService, mock(PersonaRepositoryPort.class), encoder, totp, crypto, settings,
            contextoService, mock(AuditoriaService.class));

    @Test
    void flujoAltaVerificacionYRecovery() {
        when(contextoService.getPerfilIds(1)).thenReturn(Set.of(2));

        MfaService.MfaSetup setup = service.iniciarAlta(1, "ana");
        assertThat(setup.secret()).isNotBlank();

        String code = totp.generarCodigo(setup.secret(), totp.epochSeconds());
        List<String> recoveryCodes = service.confirmarAlta(1, code);
        assertThat(recoveryCodes).hasSize(10);
        assertThat(service.estaHabilitado(1)).isTrue();

        String challenge = challengeService.crear(1, MfaChallengeTipo.LOGIN);
        String code2 = totp.generarCodigo(setup.secret(), totp.epochSeconds());
        assertThat(service.verificarLogin(challenge, code2, null)).isEqualTo(1);
        assertThatThrownBy(() -> challengeService.buscarActivo(challenge, MfaChallengeTipo.LOGIN))
                .isInstanceOf(DomainException.class);

        String challenge2 = challengeService.crear(1, MfaChallengeTipo.LOGIN);
        String recoveryCode = recoveryCodes.get(0);
        assertThat(service.verificarLogin(challenge2, null, recoveryCode)).isEqualTo(1);

        String challenge3 = challengeService.crear(1, MfaChallengeTipo.LOGIN);
        assertThatThrownBy(() -> service.verificarLogin(challenge3, null, recoveryCode))
                .isInstanceOf(DomainException.class);
    }
}
