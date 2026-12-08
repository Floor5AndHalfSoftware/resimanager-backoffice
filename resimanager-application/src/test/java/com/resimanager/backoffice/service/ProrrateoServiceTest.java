package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.Prorrateador;
import com.resimanager.backoffice.domain.model.Propiedad;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProrrateoServiceTest {

    private final ProrrateoService service = new ProrrateoService();

    private Propiedad unidad(int id, String coef) {
        Propiedad p = new Propiedad();
        p.setPpid(id);
        p.setPpCoefParticipacion(new BigDecimal(coef));
        return p;
    }

    @Test
    void reparteProporcionalAlCoeficiente() {
        List<Prorrateador.Fraccion> fracciones = service.prorratear(new BigDecimal("1000.00"),
                List.of(unidad(1, "0.50000000"), unidad(2, "0.30000000"), unidad(3, "0.20000000")));

        assertThat(fracciones).extracting(Prorrateador.Fraccion::monto)
                .containsExactlyInAnyOrder(
                        new BigDecimal("500.00"), new BigDecimal("300.00"), new BigDecimal("200.00"));
    }

    @Test
    void laSumaCoincideConElTotalAunConResiduo() {
        List<Prorrateador.Fraccion> fracciones = service.prorratear(new BigDecimal("100.00"),
                List.of(unidad(1, "1.00000000"), unidad(2, "1.00000000"), unidad(3, "1.00000000")));

        BigDecimal suma = fracciones.stream().map(Prorrateador.Fraccion::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(suma).isEqualByComparingTo("100.00");
        assertThat(fracciones).hasSize(3);
    }

    @Test
    void sinCoeficientesRepartePorIgual() {
        List<Prorrateador.Fraccion> fracciones = service.prorratear(new BigDecimal("90.00"),
                List.of(unidad(1, "0"), unidad(2, "0"), unidad(3, "0")));

        BigDecimal suma = fracciones.stream().map(Prorrateador.Fraccion::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(suma).isEqualByComparingTo("90.00");
    }
}
