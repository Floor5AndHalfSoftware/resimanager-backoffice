package com.resimanager.backoffice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Oculta las rutas de documentacion (Scalar, OpenAPI, Swagger) cuando
 * app.api.docs-enabled es false, sin desactivar la autoconfiguracion de
 * Springdoc/Scalar ni afectar al resto de la API.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiDocsAccessFilter extends OncePerRequestFilter {

    private static final List<String> DOCS_PATHS = List.of(
            "/scalar", "/v3/api-docs", "/swagger-ui", "/api-docs"
    );

    private final boolean docsEnabled;

    public ApiDocsAccessFilter(@Value("${app.api.docs-enabled:true}") boolean docsEnabled) {
        this.docsEnabled = docsEnabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!docsEnabled) {
            String path = request.getRequestURI();
            for (String docsPath : DOCS_PATHS) {
                if (path.equals(docsPath) || path.startsWith(docsPath + "/")) {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Not Found\"}");
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
