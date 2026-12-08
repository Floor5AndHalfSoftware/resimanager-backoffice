package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.TasaCambio;
import com.resimanager.backoffice.domain.port.out.TasaCambioRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.TasaCambioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaTasaCambioAdapter implements TasaCambioRepositoryPort {

    private final TasaCambioRepository repository;

    @Override
    public List<TasaCambio> listarActivas() {
        return repository.findByStsOrderByVigenciaDesdeDesc("A");
    }

    @Override
    public Optional<TasaCambio> buscarVigente(Integer origenMonedaId, Integer destinoMonedaId, OffsetDateTime fecha) {
        List<TasaCambio> vigentes = repository.findVigentes(origenMonedaId, destinoMonedaId, fecha);
        return vigentes.stream().findFirst();
    }

    @Override
    public TasaCambio guardar(TasaCambio tasa) {
        return repository.save(tasa);
    }
}
