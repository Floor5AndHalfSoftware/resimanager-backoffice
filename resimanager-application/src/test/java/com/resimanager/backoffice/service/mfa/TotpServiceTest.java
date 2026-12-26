package com.resimanager.backoffice.service.mfa;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TotpServiceTest {

    private final TotpService totp = new TotpService();

    @Test
    void generaYValidaCodigoEnVentana() {
        String secreto = totp.generarSecreto();
        long ahora = 1_700_000_000L;
        String codigo = totp.generarCodigo(secreto, ahora);

        assertThat(totp.codigoValido(secreto, codigo, ahora)).isTrue();
        assertThat(totp.codigoValido(secreto, codigo, ahora + 30)).isTrue();
        assertThat(totp.codigoValido(secreto, codigo, ahora + 120)).isFalse();
        assertThat(totp.codigoValido(secreto, "abc", ahora)).isFalse();
    }

    @Test
    void generaUriOtpauth() {
        String secreto = totp.generarSecreto();
        String uri = totp.otpauthUri(secreto, "ana", "ResiManager");

        assertThat(uri).startsWith("otpauth://totp/");
        assertThat(uri).contains("secret=" + secreto);
        assertThat(uri).contains("issuer=ResiManager");
    }

    @Test
    void base32RoundTrip() {
        byte[] original = "secreto-totp".getBytes();
        String encoded = TotpService.base32Encode(original);
        assertThat(TotpService.base32Decode(encoded)).isEqualTo(original);
    }

    @Test
    void cifradoRoundTripYClaveRequerida() {
        String key = Base64.getEncoder().encodeToString(new byte[32]);
        MfaCryptoService crypto = new MfaCryptoService(key);

        MfaCryptoService.Cifrado cifrado = crypto.cifrar("SECRETO");
        assertThat(crypto.descifrar(cifrado.iv(), cifrado.texto())).isEqualTo("SECRETO");

        MfaCryptoService sinClave = new MfaCryptoService("");
        assertThatThrownBy(() -> sinClave.cifrar("x"))
                .isInstanceOf(com.resimanager.backoffice.domain.exception.DomainException.class);
    }
}
