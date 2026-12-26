package com.resimanager.backoffice.config.security.jwt;

import com.resimanager.backoffice.config.security.SecurityErrorWriter;
import com.resimanager.backoffice.exception.ServiceException;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;

import static com.resimanager.backoffice.utils.Constants.HEADER_AUTHORIZACION_KEY;
import static com.resimanager.backoffice.utils.Constants.SUPER_SECRET_KEY;
import static com.resimanager.backoffice.utils.Constants.TOKEN_BEARER_PREFIX;

@Slf4j
public class JWTAuthorizationFilter extends BasicAuthenticationFilter {

    public JWTAuthorizationFilter(AuthenticationManager authManager) {
        super(authManager);
    }

    private static SecretKey getSigningKey() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            byte[] hash = digest.digest(SUPER_SECRET_KEY.getBytes(StandardCharsets.UTF_8));
            return Keys.hmacShaKeyFor(hash);
        } catch (Exception e) {
            throw new RuntimeException("Error generating signing key", e);
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        log.debug("JWT Filter - Request URI: {} {}", req.getMethod(), req.getRequestURI());

        String header = req.getHeader(HEADER_AUTHORIZACION_KEY);
        String token = null;

        if (header != null && header.startsWith(TOKEN_BEARER_PREFIX)) {
            token = header;
            log.debug("JWT Filter - Token found in Authorization header");
        } else {
            Cookie[] cookies = req.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if ("jwt".equals(cookie.getName())) {
                        token = TOKEN_BEARER_PREFIX + cookie.getValue();
                        log.debug("JWT Filter - Token found in cookie");
                        break;
                    }
                }
            }
        }

        if (token == null) {
            log.debug("JWT Filter - No token found in header or cookie, continuing chain");
            chain.doFilter(req, res);
            return;
        }

        final UsernamePasswordAuthenticationToken authentication;
        try {
            authentication = getAuthentication(token);
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (ServiceException ex) {
            String code = "ACCESS_TOKEN_EXPIRED".equals(ex.getMessage())
                    ? "ACCESS_TOKEN_EXPIRED" : "INVALID_TOKEN";
            String message = "ACCESS_TOKEN_EXPIRED".equals(code)
                    ? "El token de acceso ha expirado" : "Token de acceso inválido";
            log.debug("JWT Filter - Authentication failed: {}", code);
            SecurityErrorWriter.write(res, 401, code, message);
            return;
        }

        log.debug("JWT Filter - Authentication successful for user: {}", authentication.getName());
        chain.doFilter(req, res);
    }

    private UsernamePasswordAuthenticationToken getAuthentication(String tokenWithPrefix) {
        if (tokenWithPrefix != null) {
            String token = tokenWithPrefix.replace(TOKEN_BEARER_PREFIX, "");
            try {
                SecretKey key = getSigningKey();
                String user = Jwts.parser()
                        .verifyWith(key)
                        .build()
                        .parseSignedClaims(token)
                        .getPayload()
                        .getSubject();
                if (user != null) {
                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(user, null, new ArrayList<>());
                    auth.setDetails(token);
                    return auth;
                }
            } catch (ExpiredJwtException expired) {
                throw new ServiceException("ACCESS_TOKEN_EXPIRED", 401);
            } catch (Exception exception) {
                throw new ServiceException("INVALID_TOKEN", 401);
            }
        }
        return null;
    }
}
