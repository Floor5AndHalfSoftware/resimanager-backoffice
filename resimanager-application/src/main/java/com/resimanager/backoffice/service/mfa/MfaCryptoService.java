package com.resimanager.backoffice.service.mfa;

import com.resimanager.backoffice.domain.exception.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cifrado AES-256-GCM para el secreto TOTP.
 */
@Service
public class MfaCryptoService {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKeySpec key;

    public MfaCryptoService(@Value("${app.security.mfa.encryption-key:}") String keyBase64) {
        if (keyBase64 == null || keyBase64.isBlank()) {
            this.key = null;
        } else {
            byte[] bytes = Base64.getDecoder().decode(keyBase64.trim());
            if (bytes.length != 32) {
                throw new IllegalArgumentException("MFA_ENCRYPTION_KEY debe ser una clave base64 de 32 bytes");
            }
            this.key = new SecretKeySpec(bytes, "AES");
        }
    }

    public Cifrado cifrar(String texto) {
        requireKey();
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            return new Cifrado(Base64.getEncoder().encodeToString(cifrado),
                    Base64.getEncoder().encodeToString(iv));
        } catch (Exception e) {
            throw new DomainException("No se pudo cifrar el secreto MFA", e);
        }
    }

    public String descifrar(String ivBase64, String textoBase64) {
        requireKey();
        try {
            byte[] iv = Base64.getDecoder().decode(ivBase64);
            byte[] cifrado = Base64.getDecoder().decode(textoBase64);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(cifrado), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new DomainException("No se pudo descifrar el secreto MFA", e);
        }
    }

    private void requireKey() {
        if (key == null) {
            throw new DomainException("MFA_ENCRYPTION_KEY no está configurada");
        }
    }

    public record Cifrado(String texto, String iv) {
    }
}
