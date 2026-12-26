package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.MfaTrustedDevice;
import com.resimanager.backoffice.domain.port.out.MfaTrustedDeviceRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.MfaTrustedDeviceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaMfaTrustedDeviceAdapter implements MfaTrustedDeviceRepositoryPort {

    private final MfaTrustedDeviceRepository repository;

    @Override
    public MfaTrustedDevice guardar(MfaTrustedDevice device) {
        return repository.save(device);
    }

    @Override
    public Optional<MfaTrustedDevice> buscarPorHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash);
    }

    @Override
    public Optional<MfaTrustedDevice> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public List<MfaTrustedDevice> listarPorPersonaId(Integer personaId) {
        return repository.findByPersonaId(personaId);
    }

    @Override
    public void revocarPorPersonaId(Integer personaId) {
        repository.findByPersonaId(personaId).forEach(device -> {
            device.setRevocado("S");
            repository.save(device);
        });
    }
}
