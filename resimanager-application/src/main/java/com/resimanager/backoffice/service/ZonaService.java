package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.domain.port.in.ZonaUseCase;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ZonaService implements ZonaUseCase {

    private final ZonaRepositoryPort zonaRepositoryPort;
    private final ConjuntoRepositoryPort conjuntoRepositoryPort;
    private final PersonaRepositoryPort personaRepositoryPort;

    @Override
    @Transactional(readOnly = true)
    public List<Zona> listarPorConjunto(Integer conjuntoId) {
        return zonaRepositoryPort.listarPorConjunto(conjuntoId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Zona> obtenerZona(Integer id) {
        return zonaRepositoryPort.buscarPorId(id);
    }

    @Override
    @Transactional
    public Zona crearZona(Integer conjuntoId, TipoZona tipo, String nombre, Integer pisos,
                          Integer unidadesPorPiso, Integer orden, String ejecutor, String estacion) {
        conjuntoRepositoryPort.buscarPorId(conjuntoId)
                .orElseThrow(() -> new DomainException("Conjunto no encontrado con ID: " + conjuntoId));
        if (nombre == null || nombre.isBlank()) {
            throw new DomainException("El nombre de la zona es obligatorio");
        }
        if (zonaRepositoryPort.existePorConjuntoYNombre(conjuntoId, nombre.trim())) {
            throw new DomainException("Ya existe una zona con ese nombre en el conjunto");
        }
        Integer usuarioId = findPersonaIdByUsuario(ejecutor);

        Zona zona = new Zona();
        zona.setConjId(conjuntoId);
        zona.setTipo(tipo);
        zona.setNombre(nombre.trim());
        zona.setPisos(pisos);
        zona.setUnidadesPorPiso(unidadesPorPiso);
        zona.setOrden(orden != null ? orden : 0);
        zona.setSts("A");
        zona.setUsrCrea(usuarioId);
        zona.setFchHorCrea(OffsetDateTime.now());
        zona.setEstCrea(estacion);
        zona.setUsrMod(usuarioId);
        zona.setFchHorMod(OffsetDateTime.now());
        zona.setEstMod(estacion);
        zona.validarEstructura();
        return zonaRepositoryPort.guardar(zona);
    }

    @Override
    @Transactional
    public Zona actualizarZona(Integer id, TipoZona tipo, String nombre, Integer pisos,
                               Integer unidadesPorPiso, Integer orden, Estatus estatus,
                               String ejecutor, String estacion) {
        Zona zona = zonaRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new DomainException("Zona no encontrada con ID: " + id));
        if (tipo != null) zona.setTipo(tipo);
        if (nombre != null) zona.setNombre(nombre.trim());
        if (pisos != null) zona.setPisos(pisos);
        if (unidadesPorPiso != null) zona.setUnidadesPorPiso(unidadesPorPiso);
        if (orden != null) zona.setOrden(orden);
        if (estatus != null) zona.setSts(estatus.codigo());

        Integer usuarioId = findPersonaIdByUsuario(ejecutor);
        zona.setUsrMod(usuarioId);
        zona.setFchHorMod(OffsetDateTime.now());
        zona.setEstMod(estacion);
        zona.validarEstructura();
        return zonaRepositoryPort.guardar(zona);
    }

    @Override
    @Transactional
    public void inactivarZona(Integer id, String ejecutor, String estacion) {
        Zona zona = zonaRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new DomainException("Zona no encontrada con ID: " + id));
        zona.setSts("I");
        zona.setUsrMod(findPersonaIdByUsuario(ejecutor));
        zona.setFchHorMod(OffsetDateTime.now());
        zona.setEstMod(estacion);
        zonaRepositoryPort.guardar(zona);
    }

    private Integer findPersonaIdByUsuario(String username) {
        return personaRepositoryPort.buscarPorUsuario(username)
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + username));
    }
}
