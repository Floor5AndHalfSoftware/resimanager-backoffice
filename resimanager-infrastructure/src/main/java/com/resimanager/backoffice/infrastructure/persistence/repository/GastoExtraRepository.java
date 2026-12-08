package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GastoExtraRepository extends JpaRepository<GastoExtra, Integer> {

    List<GastoExtra> findByConjIdOrderByFechaDesc(Integer conjId);

    List<GastoExtra> findByConjIdAndEstadoOrderByFechaDesc(Integer conjId, EstadoGasto estado);
}
