package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConfiguracionTarifaRepository extends JpaRepository<ConfiguracionTarifa, Integer> {

    List<ConfiguracionTarifa> findByConjIdAndStsOrderByVigenciaDesdeDesc(Integer conjId, String sts);
}
