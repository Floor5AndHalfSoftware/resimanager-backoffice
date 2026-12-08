package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.FacturaLinea;
import com.resimanager.backoffice.domain.port.out.FacturaLineaRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.FacturaLineaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class JpaFacturaLineaAdapter implements FacturaLineaRepositoryPort {

    private final FacturaLineaRepository repository;

    @Override
    public FacturaLinea guardar(FacturaLinea linea) {
        return repository.save(linea);
    }

    @Override
    public List<FacturaLinea> listarPorFactura(Integer facturaId) {
        return repository.findByFacturaIdOrderById(facturaId);
    }
}
