package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.TasaCambio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface TasaCambioRepository extends JpaRepository<TasaCambio, Integer> {

    List<TasaCambio> findByStsOrderByVigenciaDesdeDesc(String sts);

    @Query("""
            SELECT t FROM TasaCambio t
            WHERE t.origenMonedaId = :origen
              AND t.destinoMonedaId = :destino
              AND t.sts = 'A'
              AND t.vigenciaDesde <= :fecha
              AND (t.vigenciaHasta IS NULL OR t.vigenciaHasta >= :fecha)
            ORDER BY t.vigenciaDesde DESC
            """)
    List<TasaCambio> findVigentes(@Param("origen") Integer origen,
                                  @Param("destino") Integer destino,
                                  @Param("fecha") OffsetDateTime fecha);
}
