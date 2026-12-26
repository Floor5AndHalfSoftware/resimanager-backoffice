package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.controller.support.ClientAuthMode;
import com.resimanager.backoffice.controller.support.SesionService;
import com.resimanager.backoffice.domain.model.MfaChallenge;
import com.resimanager.backoffice.domain.model.MfaTrustedDevice;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.dto.LoginResponseJson;
import com.resimanager.backoffice.service.mfa.MfaChallengeService;
import com.resimanager.backoffice.service.mfa.MfaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;

@RestController
@RequestMapping(value = API_VERSION_PATH + "/auth/mfa")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "MFA", description = "Autenticación multifactor TOTP")
public class MfaController {

    private final MfaService mfaService;
    private final MfaChallengeService mfaChallengeService;
    private final SesionService sesionService;
    private final PersonaRepositoryPort personaRepositoryPort;

    @Value("${app.security.cookie-secure}")
    private boolean cookieSecure;

    @Value("${app.security.mfa.remember-device-days:30}")
    private long rememberDeviceDays;

    @Operation(summary = "Verificar código MFA y emitir sesión")
    @PostMapping("/verify")
    public ResponseEntity<LoginResponseJson> verify(@Valid @RequestBody VerifyRequest request,
                                                    @RequestHeader(value = ClientAuthMode.HEADER, required = false) String authMode,
                                                    HttpServletResponse response) {
        boolean bearerMode = ClientAuthMode.isBearer(authMode);
        Integer personaId = mfaService.verificarLogin(request.challengeToken(),
                request.code(), request.recoveryCode());
        Persona persona = personaRepositoryPort.buscarPorId(personaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        String deviceToken = null;
        if (Boolean.TRUE.equals(request.rememberDevice())) {
            deviceToken = mfaService.crearDispositivo(personaId, "Dispositivo");
            if (!bearerMode) {
                response.addCookie(deviceCookie(deviceToken));
            }
        }

        LoginResponseJson sesion = sesionService.emitir(persona, response, bearerMode);
        if (bearerMode && deviceToken != null) {
            sesion = LoginResponseJson.builder()
                    .type(sesion.type())
                    .token(sesion.token())
                    .refreshToken(sesion.refreshToken())
                    .usuario(sesion.usuario())
                    .contextosDisponibles(sesion.contextosDisponibles())
                    .accessTokenExpiresIn(sesion.accessTokenExpiresIn())
                    .mfaDeviceToken(deviceToken)
                    .build();
        }
        return ResponseEntity.ok(sesion);
    }

    @Operation(summary = "Iniciar alta de MFA (secreto/QR)")
    @PostMapping("/setup")
    public ResponseEntity<SetupResponse> setup(@RequestBody(required = false) EnrollmentRequest request) {
        Integer personaId = resolverPersonaParaAlta(request != null ? request.enrollmentToken() : null);
        Persona persona = personaRepositoryPort.buscarPorId(personaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        MfaService.MfaSetup setup = mfaService.iniciarAlta(personaId, persona.getPerUsuario());
        return ResponseEntity.ok(new SetupResponse(setup.secret(), setup.otpauthUri()));
    }

    @Operation(summary = "Confirmar alta de MFA y entregar códigos de recuperación")
    @PostMapping("/enable")
    public ResponseEntity<EnableResponse> enable(@Valid @RequestBody EnableRequest request,
                                                  @RequestHeader(value = ClientAuthMode.HEADER, required = false) String authMode,
                                                  HttpServletResponse response) {
        boolean bearerMode = ClientAuthMode.isBearer(authMode);
        boolean porToken = request.enrollmentToken() != null && !request.enrollmentToken().isBlank();
        MfaChallenge challenge = porToken
                ? mfaChallengeService.buscarActivo(request.enrollmentToken(), MfaChallengeTipo.ENROLLMENT)
                : null;
        Integer personaId = challenge != null ? challenge.getPersonaId() : personaActualId();

        List<String> codigos = mfaService.confirmarAlta(personaId, request.code());

        if (challenge != null) {
            mfaChallengeService.consumir(challenge);
            Persona persona = personaRepositoryPort.buscarPorId(personaId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
            return ResponseEntity.ok(new EnableResponse(codigos, sesionService.emitir(persona, response, bearerMode)));
        }
        return ResponseEntity.ok(new EnableResponse(codigos, null));
    }

    @Operation(summary = "Estado de MFA del usuario autenticado")
    @GetMapping("/status")
    public ResponseEntity<EstadoResponse> status() {
        MfaService.MfaEstado estado = mfaService.estado(personaActualId());
        List<DeviceDTO> dispositivos = estado.dispositivos().stream()
                .map(this::toDevice).toList();
        return ResponseEntity.ok(new EstadoResponse(estado.habilitado(), estado.obligatorio(),
                estado.recoveryCodesRestantes(), dispositivos));
    }

    @Operation(summary = "Deshabilitar MFA (contraseña + código)")
    @PostMapping("/disable")
    public ResponseEntity<Map<String, String>> disable(@Valid @RequestBody DisableRequest request) {
        mfaService.deshabilitar(personaActualId(), request.password(), request.code());
        return ResponseEntity.ok(Map.of("message", "MFA deshabilitado correctamente"));
    }

    @Operation(summary = "Regenerar códigos de recuperación")
    @PostMapping("/recovery-codes")
    public ResponseEntity<Map<String, List<String>>> recoveryCodes(@Valid @RequestBody CodeRequest request) {
        List<String> codigos = mfaService.regenerarRecoveryCodes(personaActualId(), request.code());
        return ResponseEntity.ok(Map.of("recoveryCodes", codigos));
    }

    @Operation(summary = "Listar dispositivos de confianza")
    @GetMapping("/devices")
    public ResponseEntity<List<DeviceDTO>> devices() {
        return ResponseEntity.ok(mfaService.listarDispositivos(personaActualId()).stream()
                .map(this::toDevice).toList());
    }

    @Operation(summary = "Revocar dispositivo de confianza")
    @DeleteMapping("/devices/{id}")
    public ResponseEntity<Map<String, String>> revokeDevice(@PathVariable Integer id) {
        mfaService.revocarDispositivo(personaActualId(), id);
        return ResponseEntity.ok(Map.of("message", "Dispositivo revocado"));
    }

    @Operation(summary = "Reset administrativo de MFA")
    @PreAuthorize("@permissionService.hasPermission('USUARIOS','MNJ')")
    @PostMapping("/reset/{personaId}")
    public ResponseEntity<Map<String, String>> reset(@PathVariable Integer personaId) {
        mfaService.resetPorAdmin(personaId, personaActualId());
        return ResponseEntity.ok(Map.of("message", "MFA reiniciado"));
    }

    private Integer resolverPersonaParaAlta(String enrollmentToken) {
        if (enrollmentToken != null && !enrollmentToken.isBlank()) {
            return mfaChallengeService.buscarActivo(enrollmentToken, MfaChallengeTipo.ENROLLMENT).getPersonaId();
        }
        return personaActualId();
    }

    private Integer personaActualId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión requerida");
        }
        return personaRepositoryPort.buscarPorUsuario(auth.getName())
                .map(Persona::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    private DeviceDTO toDevice(MfaTrustedDevice device) {
        return new DeviceDTO(device.getId(), device.getEtiqueta(),
                device.getExpira() != null ? device.getExpira().toString() : null,
                "S".equals(device.getRevocado()));
    }

    private Cookie deviceCookie(String value) {
        Cookie cookie = new Cookie("mfa_device", value);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/v1/auth");
        cookie.setMaxAge((int) (rememberDeviceDays * 86_400));
        cookie.setAttribute("SameSite", cookieSecure ? "None" : "Lax");
        return cookie;
    }

    public record VerifyRequest(@NotBlank String challengeToken, String code, String recoveryCode,
                                Boolean rememberDevice) {
    }

    public record EnrollmentRequest(String enrollmentToken) {
    }

    public record EnableRequest(String enrollmentToken, @NotBlank String code) {
    }

    public record DisableRequest(@NotBlank String password, @NotBlank String code) {
    }

    public record CodeRequest(@NotBlank String code) {
    }

    public record SetupResponse(String secret, String otpauthUri) {
    }

    public record EnableResponse(List<String> recoveryCodes, LoginResponseJson sesion) {
    }

    public record EstadoResponse(boolean habilitado, boolean obligatorio, long recoveryCodesRestantes,
                                 List<DeviceDTO> dispositivos) {
    }

    public record DeviceDTO(Integer id, String etiqueta, String expira, boolean revocado) {
    }
}
