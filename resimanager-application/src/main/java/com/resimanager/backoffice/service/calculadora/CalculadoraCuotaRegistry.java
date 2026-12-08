package com.resimanager.backoffice.service.calculadora;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.CalculadoraCuota;
import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.ResultadoCalculo;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CalculadoraCuotaRegistry {

    private final List<CalculadoraCuota> calculadoras;

    public CalculadoraCuotaRegistry(List<CalculadoraCuota> calculadoras) {
        this.calculadoras = calculadoras;
    }

    public ResultadoCalculo calcular(ConfiguracionTarifa tarifa, Propiedad propiedad) {
        return calculadoras.stream()
                .filter(c -> c.soporta(propiedad.getPpTipoUnidad()))
                .findFirst()
                .orElseThrow(() -> new DomainException(
                        "No hay calculadora para el tipo de unidad " + propiedad.getPpTipoUnidad()))
                .calcular(tarifa, propiedad);
    }
}
