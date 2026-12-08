package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.ZonaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaZonaAdapter implements ZonaRepositoryPort {

    private final ZonaRepository repository;

    @Override
    public List<Zona> listarPorConjunto(Integer conjuntoId) {
        return repository.findByConjIdOrderByOrdenAsc(conjuntoId);
    }

    @Override
    public List<Zona> listarActivasPorConjunto(Integer conjuntoId) {
        return repository.findByConjIdAndStsOrderByOrdenAsc(conjuntoId, "A");
    }

    @Override
    public Optional<Zona> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public boolean existePorConjuntoYNombre(Integer conjuntoId, String nombre) {
        return repository.existsByConjIdAndNombreIgnoreCase(conjuntoId, nombre);
    }

    @Override
    public Zona guardar(Zona zona) {
        return repository.save(zona);
    }
}
