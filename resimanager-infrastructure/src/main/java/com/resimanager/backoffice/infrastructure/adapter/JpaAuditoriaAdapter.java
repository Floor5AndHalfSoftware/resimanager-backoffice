package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.LogOperacion;
import com.resimanager.backoffice.domain.port.out.AuditoriaRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.LogOperacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaAuditoriaAdapter implements AuditoriaRepositoryPort {

    private final LogOperacionRepository repository;

    @Override
    public LogOperacion guardar(LogOperacion log) {
        return repository.save(log);
    }
}
