package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.MfaUsuario;
import com.resimanager.backoffice.domain.port.out.MfaUsuarioRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.MfaUsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaMfaUsuarioAdapter implements MfaUsuarioRepositoryPort {

    private final MfaUsuarioRepository repository;

    @Override
    public Optional<MfaUsuario> buscarPorPersonaId(Integer personaId) {
        return repository.findByPersonaId(personaId);
    }

    @Override
    public MfaUsuario guardar(MfaUsuario configuracion) {
        return repository.save(configuracion);
    }
}
