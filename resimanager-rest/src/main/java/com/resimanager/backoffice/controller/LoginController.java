package com.resimanager.backoffice.controller;

import com.resimanager.backoffice.controller.support.ClientAuthMode;
import com.resimanager.backoffice.controller.support.SesionService;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.enums.MfaChallengeTipo;
import com.resimanager.backoffice.domain.port.in.RefreshTokenUseCase;
import com.resimanager.backoffice.dto.LoginRequestJson;
import com.resimanager.backoffice.dto.LoginResponseJson;
import com.resimanager.backoffice.service.UserService;
import com.resimanager.backoffice.service.mfa.MfaChallengeService;
import com.resimanager.backoffice.service.mfa.MfaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static com.resimanager.backoffice.utils.Constants.API_VERSION_PATH;
import static com.resimanager.backoffice.utils.Constants.LOGOUT_PATH;
import static com.resimanager.backoffice.utils.Constants.REFRESH_COOKIE_NAME;

@RestController
@RequestMapping(value = API_VERSION_PATH)
@Validated
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Autenticación", description = "Login y gestión de sesión de usuario")
public class LoginController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final MfaService mfaService;
    private final MfaChallengeService mfaChallengeService;
    private final SesionService sesionService;
    private final RefreshTokenUseCase refreshTokenUseCase;

    @Operation(
            summary = "Iniciar sesión",
            description = """
                    Autentica al usuario. La contraseña debe enviarse codificada en Base64.

                    Si la cuenta tiene MFA habilitado, la respuesta indica `mfaRequired` y un `challengeToken`
                    (no se emiten cookies hasta verificar el segundo factor). Si MFA es obligatorio y no está
                    enrolado, indica `mfaEnrollmentRequired` con un `enrollmentToken`.

                    En caso contrario se emiten las cookies HttpOnly `jwt` y `refresh` y se devuelven los
                    contextos disponibles y `accessTokenExpiresIn`.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login exitoso o desafío MFA",
                    content = @Content(schema = @Schema(implementation = LoginResponseJson.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales incorrectas",
                    content = @Content(examples = @ExampleObject(value = "{\"error\": \"Credenciales inválidas\"}"))),
            @ApiResponse(responseCode = "400", description = "Petición mal formada - falta usuario o contraseña")
    })
    @SecurityRequirements
    @PostMapping(value = "/login", produces = "application/json", consumes = "application/json")
    public ResponseEntity<LoginResponseJson> login(
            @Valid @RequestBody @NotNull LoginRequestJson loginRequestJson,
            @CookieValue(name = "mfa_device", required = false) String mfaDeviceCookie,
            @RequestHeader(value = ClientAuthMode.MFA_DEVICE_HEADER, required = false) String mfaDeviceHeader,
            @RequestHeader(value = ClientAuthMode.HEADER, required = false) String authMode,
            HttpServletResponse response) {
        log.info("Login attempt for user: {}", loginRequestJson.username());
        boolean bearerMode = ClientAuthMode.isBearer(authMode);
        String mfaDeviceToken = mfaDeviceCookie != null && !mfaDeviceCookie.isBlank()
                ? mfaDeviceCookie : mfaDeviceHeader;

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequestJson.username(), loginRequestJson.password())
        );

        if (!authentication.isAuthenticated()) {
            throw new UsernameNotFoundException("invalid user request");
        }

        Persona persona = userService.getUserByUsername(loginRequestJson.username())
                .orElseThrow(() -> new UsernameNotFoundException("User not found after authentication"));

        if (mfaService.estaHabilitado(persona.getId())) {
            if (mfaService.esDispositivoConfiable(persona.getId(), mfaDeviceToken)) {
                return ResponseEntity.ok(sesionService.emitir(persona, response, bearerMode));
            }
            String challenge = mfaChallengeService.crear(persona.getId(), MfaChallengeTipo.LOGIN);
            return ResponseEntity.ok(LoginResponseJson.builder()
                    .mfaRequired(true)
                    .challengeToken(challenge)
                    .methods(List.of("TOTP", "RECOVERY"))
                    .build());
        }

        if (mfaService.esObligatorio(persona.getId())) {
            String enrollment = mfaChallengeService.crear(persona.getId(), MfaChallengeTipo.ENROLLMENT);
            return ResponseEntity.ok(LoginResponseJson.builder()
                    .mfaEnrollmentRequired(true)
                    .enrollmentToken(enrollment)
                    .build());
        }

        return ResponseEntity.ok(sesionService.emitir(persona, response, bearerMode));
    }

    @Operation(
            summary = "Cerrar sesión",
            description = "Revoca en servidor el refresh token de la sesión y limpia las cookies HttpOnly."
    )
    @SecurityRequirements
    @PostMapping(LOGOUT_PATH)
    public ResponseEntity<Map<String, String>> logout(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshTokenCookie,
            @RequestBody(required = false) LogoutRequest request,
            HttpServletResponse response) {
        log.info("Logout - Cerrando sesión");
        String refreshToken = refreshTokenCookie != null && !refreshTokenCookie.isBlank()
                ? refreshTokenCookie
                : (request != null ? request.refreshToken() : null);
        refreshTokenUseCase.revocar(refreshToken);
        sesionService.limpiarCookies(response);
        return ResponseEntity.ok(Map.of("message", "Sesión cerrada correctamente"));
    }

    public record LogoutRequest(String refreshToken) {
    }
}
