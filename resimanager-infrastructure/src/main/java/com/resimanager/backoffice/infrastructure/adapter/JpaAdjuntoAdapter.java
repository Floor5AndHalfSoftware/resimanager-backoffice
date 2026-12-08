package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Adjunto;
import com.resimanager.backoffice.domain.port.out.AdjuntoRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.AdjuntoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaAdjuntoAdapter implements AdjuntoRepositoryPort {

    private final AdjuntoRepository repository;

    @Override
    public Adjunto guardar(Adjunto adjunto) {
        return repository.save(adjunto);
    }

    @Override
    public List<Adjunto> listarPorGasto(Integer gastoId) {
        return repository.findByGastoIdOrderById(gastoId);
    }

    @Override
    public Optional<Adjunto> buscarPorId(Integer id) {
        return repository.findById(id);
    }
}
