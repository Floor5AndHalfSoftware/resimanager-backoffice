package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.PerfPersZona;
import com.resimanager.backoffice.domain.port.out.PerfPersZonaRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.PerfPersZonaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaPerfPersZonaAdapter implements PerfPersZonaRepositoryPort {

    private final PerfPersZonaRepository repository;

    @Override
    public List<PerfPersZona> listarActivasPorPersonaId(Integer personaId) {
        return repository.findByPersonaIdAndSts(personaId, "A");
    }

    @Override
    public List<PerfPersZona> listarActivasPorZonaId(Integer zonaId) {
        return repository.findByZonaIdAndSts(zonaId, "A");
    }

    @Override
    public Optional<PerfPersZona> buscarPorPersonaZonaPerfil(Integer personaId, Integer zonaId, Integer perfilId) {
        return repository.findByPersonaIdAndZonaIdAndPerfilId(personaId, zonaId, perfilId);
    }

    @Override
    public Optional<PerfPersZona> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public PerfPersZona guardar(PerfPersZona asignacion) {
        return repository.save(asignacion);
    }

    @Override
    public void eliminar(Integer id) {
        repository.deleteById(id);
    }
}
