package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.Administradora;
import com.resimanager.backoffice.domain.model.Conjunto;
import com.resimanager.backoffice.domain.model.PerfilesUsuario;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.ResultadoPaginado;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.port.in.UsuarioUseCase;
import com.resimanager.backoffice.domain.port.out.PasswordEncoderPort;
import com.resimanager.backoffice.domain.port.out.AdministradoraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfPersAdministradoraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfPersConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PerfPersZonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UsuarioService implements UsuarioUseCase {

    private final PersonaRepositoryPort personaRepositoryPort;
    private final PerfPersAdministradoraRepositoryPort perfPersAdministradoraRepositoryPort;
    private final PerfPersConjuntoRepositoryPort perfPersConjuntoRepositoryPort;
    private final PerfPersZonaRepositoryPort perfPersZonaRepositoryPort;
    private final AdministradoraRepositoryPort administradoraRepositoryPort;
    private final ConjuntoRepositoryPort conjuntoRepositoryPort;
    private final ZonaRepositoryPort zonaRepositoryPort;
    private final PasswordEncoderPort passwordEncoderPort;
    private final AuditoriaService auditoriaService;

    @Override
    @Transactional(readOnly = true)
    public ResultadoPaginado<Persona> obtenerUsuarios(Estatus estatus, String busqueda, int pagina, int limite) {
        return personaRepositoryPort.buscarConFiltros(estatus, busqueda, pagina, limite);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Persona> obtenerUsuario(Integer usuarioId) {
        return personaRepositoryPort.buscarPorId(usuarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public PerfilesUsuario obtenerPerfilesDeUsuario(Integer personaId) {
        Persona persona = personaRepositoryPort.buscarPorId(personaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        List<PerfilesUsuario.ContextoPerfil> contextos = new ArrayList<>();

        var ppaList = perfPersAdministradoraRepositoryPort.listarActivasPorPersonaId(personaId);
        var ppaByAdm = ppaList.stream()
                .collect(Collectors.groupingBy(ppa -> ppa.getId().getPpaAdmid()));

        if (!ppaByAdm.isEmpty()) {
            List<Administradora> admins = administradoraRepositoryPort.buscarActivasPorIds(List.copyOf(ppaByAdm.keySet()));
            for (Administradora adm : admins) {
                List<PerfilesUsuario.PerfilSimple> perfiles = ppaByAdm.get(adm.getId()).stream()
                        .map(ppa -> new PerfilesUsuario.PerfilSimple(
                                ppa.getPpaPrfid().getId(), ppa.getPpaPrfid().getPrfNombre()))
                        .toList();
                contextos.add(new PerfilesUsuario.ContextoPerfil(
                        "ADMINISTRADORA", adm.getId(), adm.getAdmNombre(), perfiles));
            }
        }

        var ppcList = perfPersConjuntoRepositoryPort.listarActivasPorPersonaId(personaId);
        var ppcByConj = ppcList.stream()
                .collect(Collectors.groupingBy(ppc -> ppc.getId().getPpcConjid()));

        if (!ppcByConj.isEmpty()) {
            List<Conjunto> conjuntos = conjuntoRepositoryPort.buscarActivosPorIds(List.copyOf(ppcByConj.keySet()));
            for (Conjunto conj : conjuntos) {
                List<PerfilesUsuario.PerfilSimple> perfiles = ppcByConj.get(conj.getId()).stream()
                        .map(ppc -> new PerfilesUsuario.PerfilSimple(
                                ppc.getPpcPrfid().getId(), ppc.getPpcPrfid().getPrfNombre()))
                        .toList();
                contextos.add(new PerfilesUsuario.ContextoPerfil(
                        "CONJUNTO", conj.getId(), conj.getConjNombre(), perfiles));
            }
        }

        var ppzList = perfPersZonaRepositoryPort.listarActivasPorPersonaId(personaId);
        var ppzByZona = ppzList.stream()
                .collect(Collectors.groupingBy(ppz -> ppz.getZonaId()));
        for (var entry : ppzByZona.entrySet()) {
            var zonaOpt = zonaRepositoryPort.buscarPorId(entry.getKey());
            if (zonaOpt.isEmpty()) continue;
            List<PerfilesUsuario.PerfilSimple> perfiles = entry.getValue().stream()
                    .map(ppz -> new PerfilesUsuario.PerfilSimple(ppz.getPerfilId(), "Perfil " + ppz.getPerfilId()))
                    .toList();
            contextos.add(new PerfilesUsuario.ContextoPerfil(
                    "TORRE", zonaOpt.get().getId(), zonaOpt.get().getNombre(), perfiles));
        }

        return new PerfilesUsuario(persona, contextos);
    }

    @Override
    @Transactional
    public Persona crearUsuario(String documento, String nombre, String apellido, String telefono,
                                String email, String usuario, String password, Estatus estatus,
                                String ejecutor, String estacion) {
        String doc = documento != null ? documento.trim() : "";
        String mail = email != null ? email.trim() : "";
        String username = usuario != null ? usuario.trim() : "";

        if (personaRepositoryPort.existePorDocumento(doc)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una persona con ese documento");
        }
        if (personaRepositoryPort.existePorUsuario(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El nombre de usuario ya está en uso");
        }
        if (personaRepositoryPort.existePorEmail(mail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El email ya está registrado");
        }
        if (password == null || password.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La contraseña no cumple la política mínima (8 caracteres)");
        }

        Persona ejecutorEntidad = personaRepositoryPort.buscarPorUsuario(ejecutor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejecutor no encontrado"));

        Persona persona = new Persona();
        persona.setPerDocIdent(doc);
        persona.setPerNombre(nombre.trim());
        persona.setPerApellido(apellido.trim());
        persona.setPerTlfCel(telefono.trim());
        persona.setPerEMail(mail);
        persona.setPerUsuario(username);
        persona.setPerClave(passwordEncoderPort.codificar(password));
        persona.setPerSts(estatus != null ? estatus.codigo() : Estatus.ACTIVO.codigo());
        persona.setPerUsrcrea(ejecutorEntidad);
        persona.setPerFchHorCrea(OffsetDateTime.now());
        persona.setPerEstCrea(estacion);
        persona.setPerUsrmod(ejecutorEntidad);
        persona.setPerFchHorMod(OffsetDateTime.now());
        persona.setPerEstMod(estacion);

        Persona guardada = personaRepositoryPort.guardar(persona);
        auditoriaService.registrar("Persona", guardada.getId(), OperacionAuditoria.INS,
                ejecutorEntidad.getId(), "Alta de usuario", estacion);
        return guardada;
    }

    @Override
    @Transactional
    public Persona actualizarUsuario(Integer id, String nombre, String apellido, String telefono,
                                     String email, Estatus estatus, String ejecutor, String estacion) {
        Persona persona = personaRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Persona ejecutorEntidad = personaRepositoryPort.buscarPorUsuario(ejecutor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejecutor no encontrado"));

        if (nombre != null && !nombre.isBlank()) persona.setPerNombre(nombre.trim());
        if (apellido != null && !apellido.isBlank()) persona.setPerApellido(apellido.trim());
        if (telefono != null && !telefono.isBlank()) persona.setPerTlfCel(telefono.trim());
        if (email != null && !email.isBlank()) persona.setPerEMail(email.trim());
        if (estatus != null) persona.setPerSts(estatus.codigo());

        persona.setPerUsrmod(ejecutorEntidad);
        persona.setPerFchHorMod(OffsetDateTime.now());
        persona.setPerEstMod(estacion);

        return personaRepositoryPort.guardar(persona);
    }

    @Override
    @Transactional
    public void inactivarUsuario(Integer id, String ejecutor, String estacion) {
        Persona persona = personaRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Persona ejecutorEntidad = personaRepositoryPort.buscarPorUsuario(ejecutor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejecutor no encontrado"));

        persona.setPerSts("I");
        persona.setPerUsrmod(ejecutorEntidad);
        persona.setPerFchHorMod(OffsetDateTime.now());
        persona.setPerEstMod(estacion);

        personaRepositoryPort.guardar(persona);
    }
}