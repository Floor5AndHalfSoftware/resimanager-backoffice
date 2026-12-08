package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.model.ResultadoPaginado;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.port.in.PropietarioUseCase;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropietarioRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PropietarioService implements PropietarioUseCase {

    private final PropietarioRepositoryPort propietarioRepositoryPort;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final PropiedadRepositoryPort propiedadRepositoryPort;
    private final AuditoriaService auditoriaService;

    @Override
    @Transactional(readOnly = true)
    public ResultadoPaginado<Propietario> obtenerPropietarios(Estatus estatus, Integer conjuntoId,
                                                              String busqueda, int pagina, int limite) {
        return propietarioRepositoryPort.buscarConFiltros(estatus, conjuntoId, busqueda, pagina, limite);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Propietario> obtenerPropietario(Integer id) {
        return propietarioRepositoryPort.buscarPorId(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Propietario> obtenerPorPropiedad(Integer propiedadId) {
        return propietarioRepositoryPort.listarPorPropiedad(propiedadId);
    }

    @Override
    @Transactional
    public Propietario crearPropietario(Integer conjId, Integer perId, Integer propiedadId, BigDecimal pct,
                                        LocalDate fchDesde, LocalDate fchHasta,
                                        String ejecutor, String estacion) {
        personaRepositoryPort.buscarPorId(perId)
                .orElseThrow(() -> new DomainException("Persona no encontrada con ID: " + perId));
        Propiedad propiedad = propiedadRepositoryPort.buscarPorId(propiedadId)
                .orElseThrow(() -> new DomainException("Propiedad no encontrada con ID: " + propiedadId));
        if (!propiedad.getPpConjId().equals(conjId)) {
            throw new DomainException("La propiedad no pertenece al conjunto indicado");
        }
        if (propietarioRepositoryPort.buscarPorPropiedadYPersona(propiedadId, perId).isPresent()) {
            throw new DomainException("La persona ya es propietaria de esta unidad");
        }
        Integer ejecutorId = findPersonaIdByUsuario(ejecutor);

        Propietario propietario = new Propietario();
        propietario.setConjId(conjId);
        propietario.setPerId(perId);
        propietario.setPropiedadId(propiedadId);
        propietario.setPct(pct != null ? pct : new BigDecimal("100.00"));
        propietario.setFchDesde(fchDesde != null ? fchDesde : LocalDate.now());
        propietario.setFchHasta(fchHasta);
        propietario.setSts("A");
        propietario.setFchHorCrea(OffsetDateTime.now());
        propietario.setEstCrea(estacion);
        propietario.setFchHorMod(OffsetDateTime.now());
        propietario.setEstMod(estacion);

        Propietario guardado = propietarioRepositoryPort.guardar(propietario);
        auditoriaService.registrar("Propietario", guardado.getId(), OperacionAuditoria.INS, ejecutorId,
                "Alta de propietario persona=" + perId + " unidad=" + propiedadId, estacion);
        return guardado;
    }

    @Override
    @Transactional
    public Propietario actualizarPropietario(Integer id, Integer propiedadId, BigDecimal pct,
                                             LocalDate fchDesde, LocalDate fchHasta, Estatus estatus,
                                             String ejecutor, String estacion) {
        Propietario propietario = propietarioRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new DomainException("Propietario no encontrado con ID: " + id));
        if (propiedadId != null) propietario.setPropiedadId(propiedadId);
        if (pct != null) propietario.setPct(pct);
        if (fchDesde != null) propietario.setFchDesde(fchDesde);
        if (fchHasta != null) propietario.setFchHasta(fchHasta);
        if (estatus != null) propietario.setSts(estatus.codigo());

        Integer ejecutorId = findPersonaIdByUsuario(ejecutor);
        propietario.setFchHorMod(OffsetDateTime.now());
        propietario.setEstMod(estacion);

        Propietario guardado = propietarioRepositoryPort.guardar(propietario);
        auditoriaService.registrar("Propietario", guardado.getId(), OperacionAuditoria.MOD, ejecutorId,
                "Modificacion de propietario", estacion);
        return guardado;
    }

    @Override
    @Transactional
    public void inactivarPropietario(Integer id, String ejecutor, String estacion) {
        Propietario propietario = propietarioRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new DomainException("Propietario no encontrado con ID: " + id));
        Integer ejecutorId = findPersonaIdByUsuario(ejecutor);
        propietario.setSts("I");
        propietario.setFchHorMod(OffsetDateTime.now());
        propietario.setEstMod(estacion);
        propietarioRepositoryPort.guardar(propietario);
        auditoriaService.registrar("Propietario", id, OperacionAuditoria.ANI, ejecutorId,
                "Inactivacion de propietario", estacion);
    }

    private Integer findPersonaIdByUsuario(String username) {
        return personaRepositoryPort.buscarPorUsuario(username)
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + username));
    }
}
