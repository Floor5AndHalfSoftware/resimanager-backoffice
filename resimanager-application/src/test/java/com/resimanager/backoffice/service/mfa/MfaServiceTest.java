package com.resimanager.backoffice.service.mfa;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.MfaChallenge;
import com.resimanager.backoffice.domain.model.MfaTrustedDevice;
import com.resimanager.backoffice.domain.model.MfaUsuario;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
import com.resimanager.backoffice.domain.port.out.MfaRecoveryCodeRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MfaTrustedDeviceRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MfaUsuarioRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PasswordEncoderPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.service.AuditoriaService;
import com.resimanager.backoffice.service.ContextoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MfaServiceTest {

    private final MfaUsuarioRepositoryPort usuarioRepo = mock(MfaUsuarioRepositoryPort.class);
    private final MfaRecoveryCodeRepositoryPort recoveryRepo = mock(MfaRecoveryCodeRepositoryPort.class);
    private final MfaTrustedDeviceRepositoryPort deviceRepo = mock(MfaTrustedDeviceRepositoryPort.class);
    private final MfaChallengeService challengeService = mock(MfaChallengeService.class);
    private final PersonaRepositoryPort personaRepo = mock(PersonaRepositoryPort.class);
    private final PasswordEncoderPort encoder = mock(PasswordEncoderPort.class);
    private final TotpService totp = new TotpService();
    private final MfaCryptoService crypto = new MfaCryptoService(
            Base64.getEncoder().encodeToString("01234567890123456789012345678901".getBytes()));
    private final MfaSettings settings = new MfaSettings("1,2,3", 30, 5, 5, 15, "ResiManager");
    private final ContextoService contextoService = mock(ContextoService.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);

    private final java.util.concurrent.atomic.AtomicReference<MfaUsuario> ultimaConfig = new java.util.concurrent.atomic.AtomicReference<>();
    private final MfaService service = new MfaService(usuarioRepo, recoveryRepo, deviceRepo,
            challengeService, personaRepo, encoder, totp, crypto, settings, contextoService, auditoria);

    @BeforeEach
    void setUp() {
        doAnswer(inv -> {
            MfaUsuario config = inv.getArgument(0);
            if (config == null) return null;
            if (config.getId() == null) config.setId(1);
            ultimaConfig.set(config);
            return config;
        }).when(usuarioRepo).guardar(any());
        when(recoveryRepo.guardar(any())).thenAnswer(inv -> inv.getArgument(0));
        when(encoder.codificar(anyString())).thenReturn("hash");
        when(contextoService.getPerfilIds(1)).thenReturn(Set.of(2));
    }

    @Test
    void iniciaYConfirmaAlta() {
        when(usuarioRepo.buscarPorPersonaId(1)).thenReturn(Optional.empty());

        MfaService.MfaSetup setup = service.iniciarAlta(1, "ana");
        assertThat(setup.secret()).isNotBlank();
        assertThat(setup.otpauthUri()).startsWith("otpauth://totp/");

        MfaUsuario config = ultimaConfig.get();
        assertThat(crypto.descifrar(config.getIv(), config.getSecretoCifrado())).isEqualTo(setup.secret());

        when(usuarioRepo.buscarPorPersonaId(1)).thenReturn(Optional.of(config));
        String codigo = totp.generarCodigo(setup.secret(), totp.epochSeconds());
        List<String> codes = service.confirmarAlta(1, codigo);

        assertThat(codes).hasSize(10);
        assertThat(config.estaHabilitado()).isTrue();
        verify(recoveryRepo, times(10)).guardar(any());
    }

    @Test
    void verificaLoginExitoso() {
        MfaUsuario config = configHabilitada();
        when(usuarioRepo.buscarPorPersonaId(1)).thenReturn(Optional.of(config));
        MfaChallenge challenge = new MfaChallenge();
        challenge.setPersonaId(1);
        challenge.setTipo(MfaChallengeTipo.LOGIN);
        when(challengeService.buscarActivo("token", MfaChallengeTipo.LOGIN)).thenReturn(challenge);

        String secreto = crypto.descifrar(config.getIv(), config.getSecretoCifrado());
        String codigo = totp.generarCodigo(secreto, totp.epochSeconds());

        assertThat(service.verificarLogin("token", codigo, null)).isEqualTo(1);
        verify(challengeService).consumir(challenge);
    }

    @Test
    void verificaLoginFallidoRegistraFallo() {
        MfaUsuario config = configHabilitada();
        when(usuarioRepo.buscarPorPersonaId(1)).thenReturn(Optional.of(config));
        MfaChallenge challenge = new MfaChallenge();
        challenge.setPersonaId(1);
        challenge.setTipo(MfaChallengeTipo.LOGIN);
        when(challengeService.buscarActivo("token", MfaChallengeTipo.LOGIN)).thenReturn(challenge);

        assertThatThrownBy(() -> service.verificarLogin("token", "abc", null))
                .isInstanceOf(DomainException.class);
        verify(challengeService).registrarFallo(challenge);
    }

    @Test
    void esObligatorioSegunPerfiles() {
        assertThat(service.esObligatorio(1)).isTrue();
        when(contextoService.getPerfilIds(1)).thenReturn(Set.of(4));
        assertThat(service.esObligatorio(1)).isFalse();
    }

    @Test
    void deshabilitaConPasswordYCodigo() {
        Persona persona = new Persona();
        persona.setId(1);
        persona.setPerClave("hash");
        when(personaRepo.buscarPorId(1)).thenReturn(Optional.of(persona));
        when(encoder.coincide("clave", "hash")).thenReturn(true);

        MfaUsuario config = configHabilitada();
        when(usuarioRepo.buscarPorPersonaId(1)).thenReturn(Optional.of(config));
        String secreto = crypto.descifrar(config.getIv(), config.getSecretoCifrado());
        String codigo = totp.generarCodigo(secreto, totp.epochSeconds());

        service.deshabilitar(1, Base64.getEncoder().encodeToString("clave".getBytes()), codigo);

        assertThat(config.estaHabilitado()).isFalse();
        verify(recoveryRepo).eliminarPorPersonaId(1);
        verify(deviceRepo).revocarPorPersonaId(1);
    }

    @Test
    void dispositivoConfiableSoloParaSuDueno() {
        MfaTrustedDevice device = new MfaTrustedDevice();
        device.setPersonaId(1);
        device.setRevocado("N");
        device.setExpira(OffsetDateTime.now().plusDays(1));
        when(deviceRepo.buscarPorHash(anyString())).thenReturn(Optional.of(device));

        assertThat(service.esDispositivoConfiable(1, "tok")).isTrue();
        assertThat(service.esDispositivoConfiable(2, "tok")).isFalse();
        assertThat(service.esDispositivoConfiable(1, null)).isFalse();
    }

    private MfaUsuario configHabilitada() {
        MfaUsuario config = new MfaUsuario();
        config.setId(1);
        config.setPersonaId(1);
        config.setHabilitado("S");
        config.setIntentosFallidos(0);
        String secreto = totp.generarSecreto();
        MfaCryptoService.Cifrado cifrado = crypto.cifrar(secreto);
        config.setSecretoCifrado(cifrado.texto());
        config.setIv(cifrado.iv());
        return config;
    }
}
