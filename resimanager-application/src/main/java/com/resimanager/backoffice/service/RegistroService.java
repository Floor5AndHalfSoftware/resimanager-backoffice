package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.model.RegistroPropietarioCommand;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.port.in.RegistroUseCase;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PasswordEncoderPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropietarioRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistroService implements RegistroUseCase {

    private static final int PASSWORD_MIN_LENGTH = 8;

    private final PersonaRepositoryPort personaRepositoryPort;
    private final ConjuntoRepositoryPort conjuntoRepositoryPort;
    private final PropiedadRepositoryPort propiedadRepositoryPort;
    private final ZonaRepositoryPort zonaRepositoryPort;
    private final PropietarioRepositoryPort propietarioRepositoryPort;
    private final PasswordEncoderPort passwordEncoderPort;
    private final AuditoriaService auditoriaService;
    private final ContextoAccesoService contextoAccesoService;

    @Override
    @Transactional
    public Persona autorregistrar(RegistroPropietarioCommand command, String estacion) {
        Persona creador = personaRepositoryPort.buscarPorId(1)
                .orElseThrow(() -> new DomainException("Usuario de sistema no configurado"));
        return registrar(command, creador, estacion);
    }

    @Override
    @Transactional
    public Persona registrarAsistido(RegistroPropietarioCommand command, String ejecutor, String estacion) {
        Persona creador = personaRepositoryPort.buscarPorUsuario(ejecutor)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + ejecutor));
        contextoAccesoService.validarConjunto(command.conjuntoId());
        Propiedad propiedad = propiedadRepositoryPort.buscarPorId(command.propiedadId())
                .orElseThrow(() -> new DomainException("Propiedad no encontrada"));
        contextoAccesoService.validarZona(propiedad.getPpZonId());
        return registrar(command, creador, estacion);
    }

    private Persona registrar(RegistroPropietarioCommand command, Persona creador, String estacion) {
        if (command.conjuntoId() == null || command.propiedadId() == null) {
            throw new DomainException("Debe indicar el conjunto y la unidad");
        }
        conjuntoRepositoryPort.buscarPorId(command.conjuntoId())
                .orElseThrow(() -> new DomainException("Conjunto no encontrado"));

        if (zonaRepositoryPort.listarActivasPorConjunto(command.conjuntoId()).isEmpty()) {
            throw new DomainException("El condominio aún no tiene estructura configurada");
        }

        Propiedad propiedad = propiedadRepositoryPort.buscarPorId(command.propiedadId())
                .orElseThrow(() -> new DomainException("Propiedad no encontrada"));
        if (!propiedad.getPpConjId().equals(command.conjuntoId())) {
            throw new DomainException("La unidad no pertenece al conjunto indicado");
        }

        validarIdentidad(command);

        if (command.clave() == null || command.clave().length() < PASSWORD_MIN_LENGTH) {
            throw new DomainException("La contraseña no cumple la política mínima ("
                    + PASSWORD_MIN_LENGTH + " caracteres)");
        }

        Persona persona = new Persona();
        persona.setPerDocIdent(command.documento().trim());
        persona.setPerNombre(command.nombre().trim());
        persona.setPerApellido(command.apellido().trim());
        persona.setPerTlfCel(command.telefono().trim());
        persona.setPerEMail(command.email().trim());
        persona.setPerUsuario(command.usuario().trim());
        persona.setPerClave(passwordEncoderPort.codificar(command.clave()));
        persona.setPerSts("A");
        persona.setPerUsrcrea(creador);
        persona.setPerFchHorCrea(OffsetDateTime.now());
        persona.setPerEstCrea(estacion);
        persona.setPerUsrmod(creador);
        persona.setPerFchHorMod(OffsetDateTime.now());
        persona.setPerEstMod(estacion);
        Persona guardada = personaRepositoryPort.guardar(persona);

        Propietario relacion = new Propietario();
        relacion.setConjId(command.conjuntoId());
        relacion.setPerId(guardada.getId());
        relacion.setPropiedadId(command.propiedadId());
        relacion.setPct(command.porcentaje() != null ? command.porcentaje() : new BigDecimal("100.00"));
        relacion.setFchDesde(LocalDate.now());
        relacion.setSts("A");
        relacion.setFchHorCrea(OffsetDateTime.now());
        relacion.setEstCrea(estacion);
        relacion.setFchHorMod(OffsetDateTime.now());
        relacion.setEstMod(estacion);
        Propietario relacionGuardada = propietarioRepositoryPort.guardar(relacion);

        auditoriaService.registrar("Persona", guardada.getId(), OperacionAuditoria.INS, creador.getId(),
                "Registro de propietario", estacion);
        auditoriaService.registrar("Propietario", relacionGuardada.getId(), OperacionAuditoria.INS,
                creador.getId(), "Vinculacion unidad=" + command.propiedadId(), estacion);
        return guardada;
    }

    private void validarIdentidad(RegistroPropietarioCommand command) {
        if (command.documento() == null || command.documento().isBlank()) {
            throw new DomainException("El documento es obligatorio");
        }
        if (command.usuario() == null || command.usuario().isBlank()) {
            throw new DomainException("El usuario es obligatorio");
        }
        if (command.email() == null || command.email().isBlank()) {
            throw new DomainException("El email es obligatorio");
        }
        if (personaRepositoryPort.existePorDocumento(command.documento().trim())) {
            throw new DomainException("Ya existe una persona con ese documento");
        }
        if (personaRepositoryPort.existePorUsuario(command.usuario().trim())) {
            throw new DomainException("El nombre de usuario ya está en uso");
        }
        if (personaRepositoryPort.existePorEmail(command.email().trim())) {
            throw new DomainException("El email ya está registrado");
        }
    }
}
