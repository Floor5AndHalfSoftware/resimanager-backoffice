package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.MfaRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MfaRecoveryCodeRepository extends JpaRepository<MfaRecoveryCode, Integer> {

    List<MfaRecoveryCode> findByPersonaIdAndUsado(Integer personaId, String usado);

    List<MfaRecoveryCode> findByPersonaId(Integer personaId);

    void deleteByPersonaId(Integer personaId);
}
