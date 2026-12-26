package com.resimanager.backoffice.service.mfa;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Configuracion de MFA por variables de entorno.
 */
@Component
public class MfaSettings {

    private final Set<Integer> perfilesObligatorios;
    private final long rememberDeviceDays;
    private final long challengeTtlMinutes;
    private final int maxAttempts;
    private final long lockMinutes;
    private final String issuer;

    public MfaSettings(
            @Value("${app.security.mfa.required-perfiles:1,2,3}") String requiredPerfiles,
            @Value("${app.security.mfa.remember-device-days:30}") long rememberDeviceDays,
            @Value("${app.security.mfa.challenge-ttl-minutes:5}") long challengeTtlMinutes,
            @Value("${app.security.mfa.max-attempts:5}") int maxAttempts,
            @Value("${app.security.mfa.lock-minutes:15}") long lockMinutes,
            @Value("${app.security.mfa.issuer:ResiManager}") String issuer) {
        this.perfilesObligatorios = Arrays.stream(requiredPerfiles.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Integer::valueOf)
                .collect(Collectors.toSet());
        this.rememberDeviceDays = rememberDeviceDays;
        this.challengeTtlMinutes = challengeTtlMinutes;
        this.maxAttempts = maxAttempts;
        this.lockMinutes = lockMinutes;
        this.issuer = issuer;
    }

    public boolean esPerfilObligatorio(Integer perfilId) {
        return perfilesObligatorios.contains(perfilId);
    }

    public long rememberDeviceDays() {
        return rememberDeviceDays;
    }

    public long challengeTtlMinutes() {
        return challengeTtlMinutes;
    }

    public int maxAttempts() {
        return maxAttempts;
    }

    public long lockMinutes() {
        return lockMinutes;
    }

    public String issuer() {
        return issuer;
    }
}
