package com.resimanager.backoffice.infrastructure.persistence.repository;

import com.resimanager.backoffice.domain.model.MfaUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MfaUsuarioRepository extends JpaRepository<MfaUsuario, Integer> {

    Optional<MfaUsuario> findByPersonaId(Integer personaId);
}
