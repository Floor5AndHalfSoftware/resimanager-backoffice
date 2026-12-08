package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.PerfPersZona;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.port.in.AdministracionZonaUseCase;
import com.resimanager.backoffice.domain.port.out.PerfPersZonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfilRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Asignacion de administradores a zonas y control de acceso por ambito.
 */
@Service
@RequiredArgsConstructor
public class ContextoAccesoService implements AdministracionZonaUseCase {

    private final PerfPersZonaRepositoryPort perfPersZonaRepositoryPort;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final ZonaRepositoryPort zonaRepositoryPort;
    private final PerfilRepositoryPort perfilRepositoryPort;

    @Override
    public List<PerfPersZona> listarPorZona(Integer zonaId) {
        return perfPersZonaRepositoryPort.listarActivasPorZonaId(zonaId);
    }

    @Override
    public List<PerfPersZona> listarPorPersona(Integer personaId) {
        return perfPersZonaRepositoryPort.listarActivasPorPersonaId(personaId);
    }

    @Override
    public PerfPersZona asignar(Integer personaId, Integer zonaId, Integer perfilId,
                                LocalDate desde, LocalDate hasta, String ejecutor, String estacion) {
        personaRepositoryPort.buscarPorId(personaId)
                .orElseThrow(() -> new DomainException("Persona no encontrada con ID: " + personaId));
        Zona zona = zonaRepositoryPort.buscarPorId(zonaId)
                .orElseThrow(() -> new DomainException("Zona no encontrada con ID: " + zonaId));
        perfilRepositoryPort.buscarPorId(perfilId)
                .orElseThrow(() -> new DomainException("Perfil no encontrado con ID: " + perfilId));
        Integer ejecutorId = personaRepositoryPort.buscarPorUsuario(ejecutor)
                .map(Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + ejecutor));

        PerfPersZona asignacion = perfPersZonaRepositoryPort
                .buscarPorPersonaZonaPerfil(personaId, zonaId, perfilId)
                .orElseGet(PerfPersZona::new);

        boolean nueva = asignacion.getId() == null;
        asignacion.setPersonaId(personaId);
        asignacion.setZonaId(zona.getId());
        asignacion.setPerfilId(perfilId);
        asignacion.setDesde(desde != null ? desde : LocalDate.now());
        asignacion.setHasta(hasta);
        asignacion.setSts("A");
        if (nueva) {
            asignacion.setUsrCrea(ejecutorId);
            asignacion.setFchHorCrea(OffsetDateTime.now());
            asignacion.setEstCrea(estacion);
        }
        asignacion.setUsrMod(ejecutorId);
        asignacion.setFchHorMod(OffsetDateTime.now());
        asignacion.setEstMod(estacion);
        return perfPersZonaRepositoryPort.guardar(asignacion);
    }

    @Override
    public void remover(Integer id, String ejecutor, String estacion) {
        PerfPersZona asignacion = perfPersZonaRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new DomainException("Asignacion no encontrada con ID: " + id));
        Integer ejecutorId = personaRepositoryPort.buscarPorUsuario(ejecutor)
                .map(Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + ejecutor));
        asignacion.setSts("I");
        asignacion.setUsrMod(ejecutorId);
        asignacion.setFchHorMod(OffsetDateTime.now());
        asignacion.setEstMod(estacion);
        perfPersZonaRepositoryPort.guardar(asignacion);
    }

    /**
     * Valida que la zona solicitada pertenezca al ambito activo del contexto TORRE.
     */
    public void validarZona(Integer zonaId) {
        ContextoJwt contexto = contextoActual();
        if ("TORRE".equals(contexto.tipo()) && !contexto.entidadId().equals(zonaId)) {
            throw new AccessDeniedException("El usuario no tiene acceso a la zona " + zonaId);
        }
    }

    /**
     * Valida que el conjunto solicitado corresponda al ambito activo (TORRE o CONJUNTO).
     */
    public void validarConjunto(Integer conjuntoId) {
        ContextoJwt contexto = contextoActual();
        if ("CONJUNTO".equals(contexto.tipo()) && !contexto.entidadId().equals(conjuntoId)) {
            throw new AccessDeniedException("El usuario no tiene acceso al conjunto " + conjuntoId);
        }
        if ("TORRE".equals(contexto.tipo())) {
            Zona zona = zonaRepositoryPort.buscarPorId(contexto.entidadId())
                    .orElseThrow(() -> new AccessDeniedException("Zona del contexto no encontrada"));
            if (!zona.getConjId().equals(conjuntoId)) {
                throw new AccessDeniedException("La zona activa no pertenece al conjunto " + conjuntoId);
            }
        }
    }

    public ContextoJwt contextoActual() {
        var auth = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();
        if (auth == null || !(auth.getDetails() instanceof String token)) {
            return new ContextoJwt(null, null, null);
        }
        try {
            var key = signingKey();
            var claims = io.jsonwebtoken.Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            Object tipo = claims.get("contextoTipo");
            Object entidadId = claims.get("contextoEntidadId");
            Object perfilId = claims.get("contextoPerfilId");
            return new ContextoJwt(
                    tipo != null ? tipo.toString() : null,
                    entidadId instanceof Integer i ? i : null,
                    perfilId instanceof Integer i ? i : null);
        } catch (Exception e) {
            return new ContextoJwt(null, null, null);
        }
    }

    private javax.crypto.SecretKey signingKey() {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-512");
            byte[] hash = digest.digest(com.resimanager.backoffice.utils.Constants.SUPER_SECRET_KEY
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return io.jsonwebtoken.security.Keys.hmacShaKeyFor(hash);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo construir la clave de firma", e);
        }
    }

    public record ContextoJwt(String tipo, Integer entidadId, Integer perfilId) {
    }
}
