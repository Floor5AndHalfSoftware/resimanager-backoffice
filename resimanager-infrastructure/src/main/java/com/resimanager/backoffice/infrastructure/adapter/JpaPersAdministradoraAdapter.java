package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.PersAdministradora;
import com.resimanager.backoffice.domain.model.PersAdministradoraId;
import com.resimanager.backoffice.domain.port.out.PersAdministradoraRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.PersAdministradoraRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaPersAdministradoraAdapter implements PersAdministradoraRepositoryPort {

    private final PersAdministradoraRepository repository;

    @Override
    public List<PersAdministradora> listarActivasPorPersonaId(Integer personaId) {
        return repository.findActiveByPersonaId(personaId);
    }

    @Override
    public List<PersAdministradora> listarActivasPorAdministradoraId(Integer administradoraId) {
        return repository.findActiveByAdmId(administradoraId);
    }

    @Override
    public Optional<PersAdministradora> buscarPorId(Integer administradoraId, Integer personaId) {
        PersAdministradoraId id = new PersAdministradoraId();
        id.setPaAdmid(administradoraId);
        id.setPaPerid(personaId);
        return repository.findById(id);
    }

    @Override
    public Integer siguienteId() {
        return repository.siguienteId();
    }

    @Override
    public PersAdministradora guardar(PersAdministradora relacion) {
        return repository.save(relacion);
    }
}