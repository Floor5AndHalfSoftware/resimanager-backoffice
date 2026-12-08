package com.resimanager.backoffice.service.calculadora;

import com.resimanager.backoffice.domain.model.CalculadoraCuota;
import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.ResultadoCalculo;
import com.resimanager.backoffice.domain.model.enums.TipoUnidad;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class CalculadoraCuotaCasaPuesto implements CalculadoraCuota {

    @Override
    public boolean soporta(TipoUnidad tipo) {
        return tipo == TipoUnidad.CASA || tipo == TipoUnidad.PUESTO;
    }

    @Override
    public ResultadoCalculo calcular(ConfiguracionTarifa tarifa, Propiedad propiedad) {
        BigDecimal base = money(tarifa.getCuotaBase());
        BigDecimal area = money(nz(propiedad.getPpAreaM2()).multiply(nz(tarifa.getFactorArea())));
        BigDecimal plataforma = money(tarifa.getTarifaPlataforma());
        return new ResultadoCalculo(base, area, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), plataforma);
    }

    private BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
