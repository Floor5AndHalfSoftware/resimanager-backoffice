package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropietarioRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Control de acceso a facturas: ámbito (conjunto/torre) y propiedad del propietario.
 */
@Service
@RequiredArgsConstructor
public class FacturaAccesoService {

    private final ContextoAccesoService contextoAccesoService;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final PropietarioRepositoryPort propietarioRepositoryPort;

    public boolean esPropietario() {
        Integer perfilId = contextoAccesoService.contextoActual().perfilId();
        return perfilId != null && (perfilId == 4 || perfilId == 5);
    }

    public Integer personaActualId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return personaRepositoryPort.buscarPorUsuario(auth.getName())
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElse(null);
    }

    public List<Integer> misPropiedadIds() {
        Integer personaId = personaActualId();
        if (personaId == null) return List.of();
        return propietarioRepositoryPort.listarPorPersona(personaId).stream()
                .map(Propietario::getPropiedadId)
                .distinct()
                .toList();
    }

    public void validarAcceso(Integer conjuntoId, Integer propiedadId) {
        contextoAccesoService.validarConjunto(conjuntoId);
        if (esPropietario() && !misPropiedadIds().contains(propiedadId)) {
            throw new AccessDeniedException("No tiene acceso a la factura de la unidad " + propiedadId);
        }
    }

    public void validarPropiedad(Integer propiedadId) {
        if (esPropietario() && !misPropiedadIds().contains(propiedadId)) {
            throw new AccessDeniedException("No tiene acceso a la unidad " + propiedadId);
        }
    }
}
