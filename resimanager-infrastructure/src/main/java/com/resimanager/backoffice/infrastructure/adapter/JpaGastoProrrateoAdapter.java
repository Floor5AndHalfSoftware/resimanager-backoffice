package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.GastoProrrateo;
import com.resimanager.backoffice.domain.port.out.GastoProrrateoRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.GastoProrrateoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class JpaGastoProrrateoAdapter implements GastoProrrateoRepositoryPort {

    private final GastoProrrateoRepository repository;

    @Override
    public GastoProrrateo guardar(GastoProrrateo prorrateo) {
        return repository.save(prorrateo);
    }

    @Override
    public List<GastoProrrateo> listarPorGasto(Integer gastoId) {
        return repository.findByGastoId(gastoId);
    }

    @Override
    public List<GastoProrrateo> listarPorPropiedad(Integer propiedadId) {
        return repository.findByPropiedadId(propiedadId);
    }

    @Override
    @Transactional
    public void eliminarPorGasto(Integer gastoId) {
        repository.deleteByGastoId(gastoId);
    }
}
