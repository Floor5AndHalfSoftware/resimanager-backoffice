package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.ResultadoCalculo;
import com.resimanager.backoffice.domain.model.enums.TipoUnidad;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaApartamento;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaCasaPuesto;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaRegistry;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalculadoraCuotaTest {

    private final CalculadoraCuotaRegistry registry = new CalculadoraCuotaRegistry(
            List.of(new CalculadoraCuotaApartamento(), new CalculadoraCuotaCasaPuesto()));

    private ConfiguracionTarifa tarifa() {
        ConfiguracionTarifa t = new ConfiguracionTarifa();
        t.setCuotaBase(new BigDecimal("100.00"));
        t.setFactorArea(new BigDecimal("2.000000"));
        t.setFactorHabitacion(new BigDecimal("10.000000"));
        t.setTarifaPlataforma(new BigDecimal("1.00"));
        return t;
    }

    private Propiedad unidad(TipoUnidad tipo, String area, Integer habitaciones) {
        Propiedad p = new Propiedad();
        p.setPpTipoUnidad(tipo);
        p.setPpAreaM2(new BigDecimal(area));
        p.setPpHabitaciones(habitaciones);
        return p;
    }

    @Test
    void apartamentoCombinaAreaYHabitaciones() {
        ResultadoCalculo r = registry.calcular(tarifa(), unidad(TipoUnidad.APARTAMENTO, "80.00", 3));

        assertThat(r.base()).isEqualByComparingTo("100.00");
        assertThat(r.area()).isEqualByComparingTo("160.00");
        assertThat(r.habitaciones()).isEqualByComparingTo("30.00");
        assertThat(r.plataforma()).isEqualByComparingTo("1.00");
        assertThat(r.subtotal()).isEqualByComparingTo("291.00");
    }

    @Test
    void casaSoloUsaArea() {
        ResultadoCalculo r = registry.calcular(tarifa(), unidad(TipoUnidad.CASA, "120.00", null));

        assertThat(r.area()).isEqualByComparingTo("240.00");
        assertThat(r.habitaciones()).isEqualByComparingTo("0.00");
        assertThat(r.subtotal()).isEqualByComparingTo("341.00");
    }

    @Test
    void puestoSoloUsaArea() {
        ResultadoCalculo r = registry.calcular(tarifa(), unidad(TipoUnidad.PUESTO, "12.50", null));

        assertThat(r.area()).isEqualByComparingTo("25.00");
        assertThat(r.habitaciones()).isEqualByComparingTo("0.00");
        assertThat(r.subtotal()).isEqualByComparingTo("126.00");
    }
}
