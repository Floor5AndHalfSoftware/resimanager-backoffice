package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.PersConjunto;
import com.resimanager.backoffice.domain.model.PersConjuntoId;
import com.resimanager.backoffice.domain.port.out.PersConjuntoRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.PersConjuntoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaPersConjuntoAdapter implements PersConjuntoRepositoryPort {

    private final PersConjuntoRepository repository;

    @Override
    public List<PersConjunto> listarActivasPorPersonaId(Integer personaId) {
        return repository.findActiveByPersonaId(personaId);
    }

    @Override
    public List<PersConjunto> listarActivasPorConjuntoId(Integer conjuntoId) {
        return repository.findActiveByConjId(conjuntoId);
    }

    @Override
    public Optional<PersConjunto> buscarPorId(Integer conjuntoId, Integer personaId) {
        PersConjuntoId id = new PersConjuntoId();
        id.setPcConjid(conjuntoId);
        id.setPcPerid(personaId);
        return repository.findById(id);
    }

    @Override
    public Integer siguienteId() {
        return repository.siguienteId();
    }

    @Override
    public PersConjunto guardar(PersConjunto relacion) {
        return repository.save(relacion);
    }
}