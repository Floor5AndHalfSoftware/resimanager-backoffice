package com.resimanager.backoffice.controller.support;

/**
 * Modo de autenticacion solicitado por el cliente.
 * La web usa cookies HttpOnly; los clientes nativos (Capacitor) envian
 * {@code X-Auth-Mode: bearer} para recibir y renovar tokens en el body.
 */
public final class ClientAuthMode {

    public static final String HEADER = "X-Auth-Mode";
    public static final String BEARER = "bearer";
    public static final String MFA_DEVICE_HEADER = "X-Mfa-Device-Token";

    private ClientAuthMode() {
    }

    public static boolean isBearer(String headerValue) {
        return headerValue != null && BEARER.equalsIgnoreCase(headerValue.trim());
    }
}
