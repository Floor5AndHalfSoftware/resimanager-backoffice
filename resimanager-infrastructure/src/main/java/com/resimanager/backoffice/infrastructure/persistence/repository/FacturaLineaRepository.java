package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.FacturaLinea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FacturaLineaRepository extends JpaRepository<FacturaLinea, Integer> {

    List<FacturaLinea> findByFacturaIdOrderById(Integer facturaId);
}
