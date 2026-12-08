package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.GastoProrrateo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GastoProrrateoRepository extends JpaRepository<GastoProrrateo, Integer> {

    List<GastoProrrateo> findByGastoId(Integer gastoId);

    List<GastoProrrateo> findByPropiedadId(Integer propiedadId);

    void deleteByGastoId(Integer gastoId);
}
