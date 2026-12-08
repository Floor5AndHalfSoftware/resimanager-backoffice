package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
import com.resimanager.backoffice.domain.port.out.FacturaRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.FacturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaFacturaAdapter implements FacturaRepositoryPort {

    private final FacturaRepository repository;

    @Override
    public Factura guardar(Factura factura) {
        return repository.save(factura);
    }

    @Override
    public Optional<Factura> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public Optional<Factura> buscarActivaPorPropiedadYPeriodo(Integer propiedadId, String periodo) {
        return repository.findFirstByPropiedadIdAndPeriodoAndEstadoNot(
                propiedadId, periodo, EstadoFactura.ANULADA);
    }

    @Override
    public List<Factura> listarPorConjuntoYPeriodo(Integer conjuntoId, String periodo) {
        return repository.findByConjIdAndPeriodoOrderById(conjuntoId, periodo);
    }

    @Override
    public List<Factura> listarPorConjunto(Integer conjuntoId) {
        return repository.findByConjIdOrderByIdDesc(conjuntoId);
    }

    @Override
    public List<Factura> listarPorPropiedad(Integer propiedadId) {
        return repository.findByPropiedadIdOrderByIdDesc(propiedadId);
    }
}
