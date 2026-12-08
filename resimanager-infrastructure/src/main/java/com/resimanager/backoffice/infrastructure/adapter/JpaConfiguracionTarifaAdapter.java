package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.port.out.ConfiguracionTarifaRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.ConfiguracionTarifaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaConfiguracionTarifaAdapter implements ConfiguracionTarifaRepositoryPort {

    private final ConfiguracionTarifaRepository repository;

    @Override
    public Optional<ConfiguracionTarifa> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public List<ConfiguracionTarifa> listarPorConjunto(Integer conjuntoId) {
        return repository.findByConjIdAndStsOrderByVigenciaDesdeDesc(conjuntoId, "A");
    }

    @Override
    public List<ConfiguracionTarifa> listarPorAmbito(Integer conjuntoId, Integer zonaId) {
        return repository.findByConjIdAndStsOrderByVigenciaDesdeDesc(conjuntoId, "A").stream()
                .filter(t -> Objects.equals(t.getZonId(), zonaId))
                .toList();
    }

    @Override
    public Optional<ConfiguracionTarifa> buscarVigente(Integer conjuntoId, Integer zonaId, LocalDate fecha) {
        return repository.findByConjIdAndStsOrderByVigenciaDesdeDesc(conjuntoId, "A").stream()
                .filter(t -> Objects.equals(t.getZonId(), zonaId))
                .filter(t -> t.vigenteEn(fecha))
                .max(Comparator.comparing(ConfiguracionTarifa::getVigenciaDesde));
    }

    @Override
    public ConfiguracionTarifa guardar(ConfiguracionTarifa tarifa) {
        return repository.save(tarifa);
    }
}
