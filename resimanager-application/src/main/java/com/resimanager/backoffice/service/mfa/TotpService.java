package com.resimanager.backoffice.service.mfa;

import com.resimanager.backoffice.domain.exception.DomainException;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;

/**
 * TOTP RFC 6238: HMAC-SHA1, 6 digitos, paso de 30 s y ventana +/-1.
 */
@Service
public class TotpService {

    private static final int DIGITS = 6;
    private static final int PERIOD_SECONDS = 30;
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom RANDOM = new SecureRandom();

    public String generarSecreto() {
        byte[] bytes = new byte[20];
        RANDOM.nextBytes(bytes);
        return base32Encode(bytes);
    }

    public String otpauthUri(String secreto, String cuenta, String issuer) {
        String label = urlEncode(issuer + ":" + cuenta);
        String issuerParam = urlEncode(issuer);
        return "otpauth://totp/" + label
                + "?secret=" + secreto
                + "&issuer=" + issuerParam
                + "&algorithm=SHA1&digits=6&period=30";
    }

    public boolean codigoValido(String secreto, String codigo, long epochSeconds) {
        if (codigo == null || !codigo.matches("\\d{6}")) {
            return false;
        }
        long paso = epochSeconds / PERIOD_SECONDS;
        for (long offset = -1; offset <= 1; offset++) {
            if (generarCodigoParaPaso(secreto, paso + offset).equals(codigo)) {
                return true;
            }
        }
        return false;
    }

    public String generarCodigo(String secreto, long epochSeconds) {
        return generarCodigoParaPaso(secreto, epochSeconds / PERIOD_SECONDS);
    }

    private String generarCodigoParaPaso(String secreto, long paso) {
        try {
            byte[] key = base32Decode(secreto);
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(paso).array());

            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24)
                    | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8)
                    | (hash[offset + 3] & 0xff);
            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (Exception e) {
            throw new DomainException("No se pudo generar el código TOTP", e);
        }
    }

    public long epochSeconds() {
        return Instant.now().getEpochSecond();
    }

    static String base32Encode(byte[] data) {
        StringBuilder result = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xff);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                result.append(ALPHABET.charAt((buffer >> (bitsLeft - 5)) & 0x1f));
                bitsLeft -= 5;
            }
        }
        if (bitsLeft > 0) {
            result.append(ALPHABET.charAt((buffer << (5 - bitsLeft)) & 0x1f));
        }
        return result.toString();
    }

    static byte[] base32Decode(String data) {
        String limpio = data.replace("=", "").replace(" ", "").toUpperCase();
        int buffer = 0;
        int bitsLeft = 0;
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        for (char c : limpio.toCharArray()) {
            int value = ALPHABET.indexOf(c);
            if (value < 0) {
                throw new DomainException("Secreto TOTP inválido");
            }
            buffer = (buffer << 5) | value;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                out.write((buffer >> (bitsLeft - 8)) & 0xff);
                bitsLeft -= 8;
            }
        }
        return out.toByteArray();
    }

    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }
}
