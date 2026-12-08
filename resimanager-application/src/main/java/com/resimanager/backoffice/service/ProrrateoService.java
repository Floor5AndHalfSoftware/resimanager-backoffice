package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Prorrateador;
import com.resimanager.backoffice.domain.model.Propiedad;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Prorrateo por coeficiente de participacion con reparto de residuo (mayor fraccion).
 * Garantiza que la suma de las fracciones sea exactamente el monto total.
 */
@Service
public class ProrrateoService implements Prorrateador {

    @Override
    public List<Fraccion> prorratear(BigDecimal montoTotal, List<Propiedad> unidades) {
        if (unidades == null || unidades.isEmpty()) {
            throw new DomainException("No hay unidades para prorratear");
        }
        BigDecimal total = montoTotal.setScale(2, RoundingMode.HALF_UP);
        long totalCents = total.movePointRight(2).longValueExact();
        if (totalCents <= 0) {
            throw new DomainException("El monto a prorratear debe ser mayor a cero");
        }

        BigDecimal sumaCoef = unidades.stream()
                .map(p -> p.getPpCoefParticipacion() != null ? p.getPpCoefParticipacion() : BigDecimal.ZERO)
                .filter(c -> c.signum() > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Detalle> detalles = new ArrayList<>();
        long asignado = 0;
        for (Propiedad unidad : unidades) {
            BigDecimal exacto;
            if (sumaCoef.signum() == 0) {
                exacto = BigDecimal.valueOf(totalCents)
                        .divide(BigDecimal.valueOf(unidades.size()), 10, RoundingMode.HALF_UP);
            } else {
                BigDecimal coef = unidad.getPpCoefParticipacion() != null
                        ? unidad.getPpCoefParticipacion() : BigDecimal.ZERO;
                exacto = BigDecimal.valueOf(totalCents).multiply(coef)
                        .divide(sumaCoef, 10, RoundingMode.HALF_UP);
            }
            long piso = exacto.setScale(0, RoundingMode.FLOOR).longValueExact();
            BigDecimal fraccion = exacto.subtract(BigDecimal.valueOf(piso));
            detalles.add(new Detalle(unidad.getPpid(), piso, fraccion));
            asignado += piso;
        }

        long residuo = totalCents - asignado;
        detalles.sort(Comparator.comparing((Detalle d) -> d.fraccion).reversed());
        for (int i = 0; i < residuo; i++) {
            detalles.get(i % detalles.size()).cents++;
        }

        return detalles.stream()
                .map(d -> new Fraccion(d.propiedadId, BigDecimal.valueOf(d.cents).movePointLeft(2)))
                .toList();
    }

    private static final class Detalle {
        private final Integer propiedadId;
        private long cents;
        private final BigDecimal fraccion;

        private Detalle(Integer propiedadId, long cents, BigDecimal fraccion) {
            this.propiedadId = propiedadId;
            this.cents = cents;
            this.fraccion = fraccion;
        }
    }
}
