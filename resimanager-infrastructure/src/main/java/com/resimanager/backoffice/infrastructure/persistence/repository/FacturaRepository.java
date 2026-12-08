package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FacturaRepository extends JpaRepository<Factura, Integer> {

    long countByEstado(com.resimanager.backoffice.domain.model.enums.EstadoFactura estado);

    Optional<Factura> findFirstByPropiedadIdAndPeriodoAndEstadoNot(
            Integer propiedadId, String periodo, EstadoFactura estado);

    List<Factura> findByConjIdAndPeriodoOrderById(Integer conjId, String periodo);

    List<Factura> findByConjIdOrderByIdDesc(Integer conjId);

    List<Factura> findByPropiedadIdOrderByIdDesc(Integer propiedadId);
}
