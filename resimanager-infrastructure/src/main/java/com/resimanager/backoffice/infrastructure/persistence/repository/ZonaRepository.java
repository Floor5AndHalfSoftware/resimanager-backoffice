package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.Zona;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ZonaRepository extends JpaRepository<Zona, Integer> {

    List<Zona> findByConjIdOrderByOrdenAsc(Integer conjId);

    List<Zona> findByConjIdAndStsOrderByOrdenAsc(Integer conjId, String sts);

    boolean existsByConjIdAndNombreIgnoreCase(Integer conjId, String nombre);
}
