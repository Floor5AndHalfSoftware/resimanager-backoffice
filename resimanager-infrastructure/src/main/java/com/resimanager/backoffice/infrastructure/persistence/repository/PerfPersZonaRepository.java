package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.PerfPersZona;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerfPersZonaRepository extends JpaRepository<PerfPersZona, Integer> {

    List<PerfPersZona> findByPersonaIdAndSts(Integer personaId, String sts);

    List<PerfPersZona> findByZonaIdAndSts(Integer zonaId, String sts);

    Optional<PerfPersZona> findByPersonaIdAndZonaIdAndPerfilId(Integer personaId, Integer zonaId, Integer perfilId);
}
