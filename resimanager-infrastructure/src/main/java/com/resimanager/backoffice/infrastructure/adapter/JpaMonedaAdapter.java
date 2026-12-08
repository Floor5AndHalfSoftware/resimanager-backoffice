package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.MonedaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaMonedaAdapter implements MonedaRepositoryPort {

    private final MonedaRepository repository;

    @Override
    public List<Moneda> listarActivas() {
        return repository.findByStsOrderByCodIsoAsc("A");
    }

    @Override
    public Optional<Moneda> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public Optional<Moneda> buscarPorCodigo(String codIso) {
        return repository.findByCodIso(codIso);
    }

    @Override
    public Moneda guardar(Moneda moneda) {
        return repository.save(moneda);
    }
}
