package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.Propietario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PropietarioRepository extends JpaRepository<Propietario, Integer> {

    long countBySts(String pptSts);

    Optional<Propietario> findByPropiedadIdAndPerId(Integer propiedadId, Integer perId);

    List<Propietario> findByPropiedadIdAndSts(Integer propiedadId, String sts);

    List<Propietario> findByConjIdAndSts(Integer conjId, String sts);

    List<Propietario> findByPerIdAndSts(Integer perId, String sts);

    @Query("""
            SELECT p FROM Propietario p
            WHERE (:estatus IS NULL OR p.sts = :estatus)
              AND (:conjuntoId IS NULL OR p.conjId = :conjuntoId)
              AND (:search IS NULL OR EXISTS (
                    SELECT 1 FROM Persona per
                    WHERE per.id = p.perId
                      AND (LOWER(per.perNombre) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                        OR LOWER(per.perApellido) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                        OR LOWER(per.perDocIdent) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                        OR LOWER(per.perEMail) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))))
            ORDER BY p.id
            """)
    Page<Propietario> findAllWithFilters(@Param("estatus") String estatus,
                                         @Param("conjuntoId") Integer conjuntoId,
                                         @Param("search") String search,
                                         Pageable pageable);
}
