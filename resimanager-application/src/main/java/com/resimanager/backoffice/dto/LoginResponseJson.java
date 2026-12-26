package com.resimanager.backoffice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
public record LoginResponseJson(
    String type,
    String token,
    UserInfoDTO usuario,
    List<ContextoDTO> contextosDisponibles,
    Long accessTokenExpiresIn,
    Boolean mfaRequired,
    Boolean mfaEnrollmentRequired,
    String challengeToken,
    String enrollmentToken,
    List<String> methods,
    String refreshToken,
    String mfaDeviceToken
) {}
