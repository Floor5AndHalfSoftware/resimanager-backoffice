package com.resimanager.backoffice.config.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Escribe respuestas de error de seguridad en JSON con un codigo estable.
 */
public final class SecurityErrorWriter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SecurityErrorWriter() {
    }

    public static void write(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("message", message);
        MAPPER.writeValue(response.getWriter(), body);
    }
}
