package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.MfaRecoveryCode;
import com.resimanager.backoffice.domain.port.out.MfaRecoveryCodeRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.MfaRecoveryCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class JpaMfaRecoveryCodeAdapter implements MfaRecoveryCodeRepositoryPort {

    private final MfaRecoveryCodeRepository repository;

    @Override
    public List<MfaRecoveryCode> listarActivosPorPersonaId(Integer personaId) {
        return repository.findByPersonaIdAndUsado(personaId, "N");
    }

    @Override
    public List<MfaRecoveryCode> listarTodosPorPersonaId(Integer personaId) {
        return repository.findByPersonaId(personaId);
    }

    @Override
    public MfaRecoveryCode guardar(MfaRecoveryCode codigo) {
        return repository.save(codigo);
    }

    @Override
    @Transactional
    public void eliminarPorPersonaId(Integer personaId) {
        repository.deleteByPersonaId(personaId);
    }
}
