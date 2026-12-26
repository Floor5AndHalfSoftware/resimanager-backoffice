package com.resimanager.backoffice.service.mfa;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.MfaChallenge;
import com.resimanager.backoffice.domain.model.MfaRecoveryCode;
import com.resimanager.backoffice.domain.model.MfaTrustedDevice;
import com.resimanager.backoffice.domain.model.MfaUsuario;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.port.out.MfaRecoveryCodeRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MfaTrustedDeviceRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MfaUsuarioRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PasswordEncoderPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.service.AuditoriaService;
import com.resimanager.backoffice.service.ContextoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class MfaService {

    private static final int RECOVERY_CODES = 10;

    private final MfaUsuarioRepositoryPort mfaUsuarioRepositoryPort;
    private final MfaRecoveryCodeRepositoryPort mfaRecoveryCodeRepositoryPort;
    private final MfaTrustedDeviceRepositoryPort mfaTrustedDeviceRepositoryPort;
    private final MfaChallengeService mfaChallengeService;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final PasswordEncoderPort passwordEncoderPort;
    private final TotpService totpService;
    private final MfaCryptoService mfaCryptoService;
    private final MfaSettings mfaSettings;
    private final ContextoService contextoService;
    private final AuditoriaService auditoriaService;

    public MfaEstado estado(Integer personaId) {
        MfaUsuario config = mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId).orElse(null);
        boolean habilitado = config != null && config.estaHabilitado();
        long codigos = mfaRecoveryCodeRepositoryPort.listarActivosPorPersonaId(personaId).size();
        List<MfaTrustedDevice> dispositivos = mfaTrustedDeviceRepositoryPort.listarPorPersonaId(personaId);
        return new MfaEstado(habilitado, esObligatorio(personaId), codigos, dispositivos);
    }

    public boolean estaHabilitado(Integer personaId) {
        return mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId)
                .map(MfaUsuario::estaHabilitado)
                .orElse(false);
    }

    public boolean esObligatorio(Integer personaId) {
        Set<Integer> perfiles = contextoService.getPerfilIds(personaId);
        return perfiles.stream().anyMatch(mfaSettings::esPerfilObligatorio);
    }

    @Transactional
    public MfaSetup iniciarAlta(Integer personaId, String username) {
        MfaUsuario existente = mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId).orElse(null);
        if (existente != null && existente.estaHabilitado()) {
            throw new DomainException("MFA ya está habilitado para esta cuenta");
        }
        String secreto = totpService.generarSecreto();
        MfaCryptoService.Cifrado cifrado = mfaCryptoService.cifrar(secreto);

        OffsetDateTime ahora = OffsetDateTime.now();
        MfaUsuario config = existente != null ? existente : new MfaUsuario();
        config.setPersonaId(personaId);
        config.setSecretoCifrado(cifrado.texto());
        config.setIv(cifrado.iv());
        config.setHabilitado("N");
        if (config.getId() == null) {
            config.setFchAlta(ahora);
            config.setIntentosFallidos(0);
            config.setUsrCrea(personaId);
            config.setFchHorCrea(ahora);
            config.setEstCrea("MFA");
        }
        config.setUsrMod(personaId);
        config.setFchHorMod(ahora);
        config.setEstMod("MFA");
        mfaUsuarioRepositoryPort.guardar(config);

        auditoriaService.registrar("MfaUsuario", personaId, OperacionAuditoria.INS, personaId,
                "Alta MFA iniciada", null);
        return new MfaSetup(secreto, totpService.otpauthUri(secreto, username, mfaSettings.issuer()));
    }

    @Transactional
    public List<String> confirmarAlta(Integer personaId, String codigo) {
        MfaUsuario config = mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId)
                .orElseThrow(() -> new DomainException("No hay alta de MFA en curso"));
        if (config.estaHabilitado()) {
            throw new DomainException("MFA ya está habilitado para esta cuenta");
        }
        String secreto = mfaCryptoService.descifrar(config.getIv(), config.getSecretoCifrado());
        if (!totpService.codigoValido(secreto, codigo, totpService.epochSeconds())) {
            throw new DomainException("Código MFA inválido");
        }

        OffsetDateTime ahora = OffsetDateTime.now();
        config.setHabilitado("S");
        config.setFchConfirmacion(ahora);
        config.setUltimoUso(ahora);
        config.setIntentosFallidos(0);
        config.setBloqueadoHasta(null);
        config.setFchHorMod(ahora);
        config.setEstMod("MFA");
        mfaUsuarioRepositoryPort.guardar(config);

        List<String> codigos = generarRecoveryCodes(personaId);
        auditoriaService.registrar("MfaUsuario", personaId, OperacionAuditoria.MOD, personaId,
                "MFA habilitado", null);
        return codigos;
    }

    @Transactional
    public Integer verificarLogin(String challengeToken, String codigo, String recoveryCode) {
        MfaChallenge challenge = mfaChallengeService.buscarActivo(challengeToken, MfaChallengeTipo.LOGIN);
        try {
            verificarCodigo(challenge.getPersonaId(), codigo, recoveryCode);
        } catch (DomainException e) {
            mfaChallengeService.registrarFallo(challenge);
            throw e;
        }
        mfaChallengeService.consumir(challenge);
        return challenge.getPersonaId();
    }

    private void verificarCodigo(Integer personaId, String codigo, String recoveryCode) {
        MfaUsuario config = mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId)
                .orElseThrow(() -> new DomainException("MFA no configurado"));
        if (!config.estaHabilitado()) {
            throw new DomainException("MFA no está habilitado");
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        if (config.estaBloqueado(ahora)) {
            throw new DomainException("MFA bloqueado temporalmente; inténtalo más tarde");
        }

        boolean valido = recoveryCode != null && !recoveryCode.isBlank()
                ? verificarRecovery(personaId, recoveryCode, ahora)
                : verificarTotp(config, codigo);

        if (!valido) {
            config.setIntentosFallidos(config.getIntentosFallidos() + 1);
            if (config.getIntentosFallidos() >= mfaSettings.maxAttempts()) {
                config.setBloqueadoHasta(ahora.plusMinutes(mfaSettings.lockMinutes()));
            }
            config.setFchHorMod(ahora);
            config.setEstMod("MFA");
            mfaUsuarioRepositoryPort.guardar(config);
            auditoriaService.registrar("MfaUsuario", personaId, OperacionAuditoria.MOD, personaId,
                    "Verificación MFA fallida", null);
            throw new DomainException("Código MFA inválido");
        }

        config.setIntentosFallidos(0);
        config.setBloqueadoHasta(null);
        config.setUltimoUso(ahora);
        config.setFchHorMod(ahora);
        config.setEstMod("MFA");
        mfaUsuarioRepositoryPort.guardar(config);
        auditoriaService.registrar("MfaUsuario", personaId, OperacionAuditoria.MOD, personaId,
                "Verificación MFA exitosa", null);
    }

    private boolean verificarTotp(MfaUsuario config, String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return false;
        }
        String secreto = mfaCryptoService.descifrar(config.getIv(), config.getSecretoCifrado());
        return totpService.codigoValido(secreto, codigo.trim(), totpService.epochSeconds());
    }

    private boolean verificarRecovery(Integer personaId, String recoveryCode, OffsetDateTime ahora) {
        String normalizado = recoveryCode.trim().toUpperCase();
        for (MfaRecoveryCode codigo : mfaRecoveryCodeRepositoryPort.listarActivosPorPersonaId(personaId)) {
            if (passwordEncoderPort.coincide(normalizado, codigo.getCodeHash())) {
                codigo.setUsado("S");
                codigo.setFchUso(ahora);
                mfaRecoveryCodeRepositoryPort.guardar(codigo);
                return true;
            }
        }
        return false;
    }

    @Transactional
    public void deshabilitar(Integer personaId, String passwordBase64, String codigo) {
        Persona persona = personaRepositoryPort.buscarPorId(personaId)
                .orElseThrow(() -> new DomainException("Persona no encontrada"));
        String password = new String(Base64.getDecoder().decode(passwordBase64));
        if (!passwordEncoderPort.coincide(password, persona.getPerClave())) {
            throw new DomainException("Contraseña incorrecta");
        }

        MfaUsuario config = mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId)
                .orElseThrow(() -> new DomainException("MFA no configurado"));
        String secreto = mfaCryptoService.descifrar(config.getIv(), config.getSecretoCifrado());
        if (!totpService.codigoValido(secreto, codigo, totpService.epochSeconds())) {
            throw new DomainException("Código MFA inválido");
        }

        config.setHabilitado("N");
        config.setFchHorMod(OffsetDateTime.now());
        config.setEstMod("MFA");
        mfaUsuarioRepositoryPort.guardar(config);
        mfaRecoveryCodeRepositoryPort.eliminarPorPersonaId(personaId);
        mfaTrustedDeviceRepositoryPort.revocarPorPersonaId(personaId);
        auditoriaService.registrar("MfaUsuario", personaId, OperacionAuditoria.MOD, personaId,
                "MFA deshabilitado", null);
    }

    @Transactional
    public List<String> regenerarRecoveryCodes(Integer personaId, String codigo) {
        MfaUsuario config = mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId)
                .orElseThrow(() -> new DomainException("MFA no configurado"));
        if (!config.estaHabilitado()) {
            throw new DomainException("MFA no está habilitado");
        }
        String secreto = mfaCryptoService.descifrar(config.getIv(), config.getSecretoCifrado());
        if (!totpService.codigoValido(secreto, codigo, totpService.epochSeconds())) {
            throw new DomainException("Código MFA inválido");
        }
        List<String> codigos = generarRecoveryCodes(personaId);
        auditoriaService.registrar("MfaUsuario", personaId, OperacionAuditoria.MOD, personaId,
                "Códigos de recuperación regenerados", null);
        return codigos;
    }

    @Transactional
    public String crearDispositivo(Integer personaId, String etiqueta) {
        String token = MfaTokens.randomToken();
        OffsetDateTime ahora = OffsetDateTime.now();
        MfaTrustedDevice device = new MfaTrustedDevice();
        device.setPersonaId(personaId);
        device.setTokenHash(MfaTokens.sha256Hex(token));
        device.setEtiqueta(etiqueta);
        device.setExpira(ahora.plusDays(mfaSettings.rememberDeviceDays()));
        device.setRevocado("N");
        device.setFchCrea(ahora);
        mfaTrustedDeviceRepositoryPort.guardar(device);
        return token;
    }

    @Transactional(readOnly = true)
    public boolean esDispositivoConfiable(Integer personaId, String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        return mfaTrustedDeviceRepositoryPort.buscarPorHash(MfaTokens.sha256Hex(token))
                .filter(d -> d.getPersonaId().equals(personaId))
                .filter(d -> d.estaVigente(ahora))
                .isPresent();
    }

    @Transactional(readOnly = true)
    public List<MfaTrustedDevice> listarDispositivos(Integer personaId) {
        return mfaTrustedDeviceRepositoryPort.listarPorPersonaId(personaId);
    }

    @Transactional
    public void revocarDispositivo(Integer personaId, Integer deviceId) {
        MfaTrustedDevice device = mfaTrustedDeviceRepositoryPort.buscarPorId(deviceId)
                .orElseThrow(() -> new DomainException("Dispositivo no encontrado"));
        if (!device.getPersonaId().equals(personaId)) {
            throw new DomainException("Dispositivo no encontrado");
        }
        device.setRevocado("S");
        mfaTrustedDeviceRepositoryPort.guardar(device);
    }

    @Transactional
    public void resetPorAdmin(Integer personaId, Integer ejecutorId) {
        mfaUsuarioRepositoryPort.buscarPorPersonaId(personaId).ifPresent(config -> {
            config.setHabilitado("N");
            config.setFchHorMod(OffsetDateTime.now());
            config.setEstMod("MFA-RESET");
            mfaUsuarioRepositoryPort.guardar(config);
        });
        mfaRecoveryCodeRepositoryPort.eliminarPorPersonaId(personaId);
        mfaTrustedDeviceRepositoryPort.revocarPorPersonaId(personaId);
        auditoriaService.registrar("MfaUsuario", personaId, OperacionAuditoria.ANI, ejecutorId,
                "MFA reiniciado por administrador", null);
    }

    private List<String> generarRecoveryCodes(Integer personaId) {
        mfaRecoveryCodeRepositoryPort.eliminarPorPersonaId(personaId);
        List<String> codigos = new ArrayList<>();
        OffsetDateTime ahora = OffsetDateTime.now();
        for (int i = 0; i < RECOVERY_CODES; i++) {
            String codigo = MfaTokens.codigoRecuperacion();
            codigos.add(codigo);
            MfaRecoveryCode entity = new MfaRecoveryCode();
            entity.setPersonaId(personaId);
            entity.setCodeHash(passwordEncoderPort.codificar(codigo));
            entity.setUsado("N");
            entity.setFchCrea(ahora);
            mfaRecoveryCodeRepositoryPort.guardar(entity);
        }
        return codigos;
    }

    public record MfaSetup(String secret, String otpauthUri) {
    }

    public record MfaEstado(boolean habilitado, boolean obligatorio, long recoveryCodesRestantes,
                            List<MfaTrustedDevice> dispositivos) {
    }
}
