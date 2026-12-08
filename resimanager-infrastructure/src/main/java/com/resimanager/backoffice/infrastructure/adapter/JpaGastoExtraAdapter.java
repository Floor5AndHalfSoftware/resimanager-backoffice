package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.GastoExtraRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaGastoExtraAdapter implements GastoExtraRepositoryPort {

    private final GastoExtraRepository repository;

    @Override
    public GastoExtra guardar(GastoExtra gasto) {
        return repository.save(gasto);
    }

    @Override
    public Optional<GastoExtra> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public List<GastoExtra> listarPorAmbito(Integer conjuntoId, Integer zonaId) {
        return repository.findByConjIdOrderByFechaDesc(conjuntoId).stream()
                .filter(g -> zonaId == null || Objects.equals(g.getZonId(), zonaId))
                .toList();
    }

    @Override
    public List<GastoExtra> listarPorEstado(Integer conjuntoId, EstadoGasto estado) {
        return repository.findByConjIdAndEstadoOrderByFechaDesc(conjuntoId, estado);
    }
}
