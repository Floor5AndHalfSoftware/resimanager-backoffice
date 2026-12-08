package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.ResultadoPaginado;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.model.enums.TipoUnidad;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.domain.port.in.PropiedadUseCase;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PropiedadService implements PropiedadUseCase {

    private final PropiedadRepositoryPort propiedadRepositoryPort;
    private final ConjuntoRepositoryPort conjuntoRepositoryPort;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final ZonaRepositoryPort zonaRepositoryPort;

    @Override
    @Transactional(readOnly = true)
    public ResultadoPaginado<Propiedad> obtenerPropiedades(Estatus estatus, Integer conjuntoId,
                                                           String busqueda, int pagina, int limite) {
        return propiedadRepositoryPort.buscarConFiltros(estatus, conjuntoId, busqueda, pagina, limite);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Propiedad> obtenerPropiedad(Integer id) {
        return propiedadRepositoryPort.buscarPorId(id);
    }

    @Override
    @Transactional
    public Propiedad crearPropiedad(Integer conjuntoId, Integer zonaId, Integer claseDePropiedadId,
                                    TipoUnidad tipoUnidad, String numero, BigDecimal areaM2,
                                    Integer habitaciones, Integer piso, BigDecimal coeficiente,
                                    String ejecutor, String estacion) {
        conjuntoRepositoryPort.buscarPorId(conjuntoId)
                .orElseThrow(() -> new DomainException("Conjunto no encontrado con ID: " + conjuntoId));
        Zona zona = obtenerZonaObligatoria(zonaId);

        Propiedad prop = new Propiedad();
        prop.setPpConjId(conjuntoId);
        prop.setPpZonId(zona.getId());
        prop.setPpCdpId(claseDePropiedadId);
        prop.setPpTipoUnidad(tipoUnidad);
        prop.setPpNumero(numero);
        prop.setPpAreaM2(areaM2);
        prop.setPpCantidad(areaM2);
        prop.setPpHabitaciones(habitaciones);
        prop.setPpPiso(piso);
        prop.setPpCoefParticipacion(coeficiente != null ? coeficiente : BigDecimal.ZERO);
        prop.setPpSts("A");
        prop.setPpUsrCrea(findPersonaIdByUsuario(ejecutor));
        prop.setPpFchHorCrea(OffsetDateTime.now());
        prop.setPpEstCrea(estacion);
        prop.setPpUsrMod(findPersonaIdByUsuario(ejecutor));
        prop.setPpFchHorMod(OffsetDateTime.now());
        prop.setPpEstMod(estacion);

        validarUnidadContraEstructura(prop, zona);
        return propiedadRepositoryPort.guardar(prop);
    }

    @Override
    @Transactional
    public Propiedad actualizarPropiedad(Integer id, Integer claseDePropiedadId, TipoUnidad tipoUnidad,
                                         String numero, BigDecimal areaM2, Integer habitaciones, Integer piso,
                                         BigDecimal coeficiente, Estatus estatus,
                                         String ejecutor, String estacion) {
        Propiedad prop = propiedadRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new DomainException("Propiedad no encontrada con ID: " + id));

        if (claseDePropiedadId != null) prop.setPpCdpId(claseDePropiedadId);
        if (tipoUnidad != null) prop.setPpTipoUnidad(tipoUnidad);
        if (numero != null) prop.setPpNumero(numero);
        if (areaM2 != null) {
            prop.setPpAreaM2(areaM2);
            prop.setPpCantidad(areaM2);
        }
        if (habitaciones != null) prop.setPpHabitaciones(habitaciones);
        if (piso != null) prop.setPpPiso(piso);
        if (coeficiente != null) prop.setPpCoefParticipacion(coeficiente);
        if (estatus != null) prop.setPpSts(estatus.codigo());

        prop.setPpUsrMod(findPersonaIdByUsuario(ejecutor));
        prop.setPpFchHorMod(OffsetDateTime.now());
        prop.setPpEstMod(estacion);

        Zona zona = obtenerZonaObligatoria(prop.getPpZonId());
        validarUnidadContraEstructura(prop, zona);
        return propiedadRepositoryPort.guardar(prop);
    }

    @Override
    @Transactional
    public void inactivarPropiedad(Integer id, String ejecutor, String estacion) {
        Propiedad prop = propiedadRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new DomainException("Propiedad no encontrada con ID: " + id));

        prop.setPpSts("I");
        prop.setPpUsrMod(findPersonaIdByUsuario(ejecutor));
        prop.setPpFchHorMod(OffsetDateTime.now());
        prop.setPpEstMod(estacion);

        propiedadRepositoryPort.guardar(prop);
    }

    private Zona obtenerZonaObligatoria(Integer zonaId) {
        if (zonaId == null) {
            throw new DomainException("La unidad requiere una zona estructural configurada");
        }
        return zonaRepositoryPort.buscarPorId(zonaId)
                .orElseThrow(() -> new DomainException("Zona no encontrada con ID: " + zonaId));
    }

    private void validarUnidadContraEstructura(Propiedad prop, Zona zona) {
        if (!zona.getConjId().equals(prop.getPpConjId())) {
            throw new DomainException("La zona no pertenece al conjunto de la unidad");
        }
        boolean compatible = switch (zona.getTipo()) {
            case EDIFICIO -> prop.getPpTipoUnidad() == TipoUnidad.APARTAMENTO;
            case CASAS -> prop.getPpTipoUnidad() == TipoUnidad.CASA;
            case ESTACIONAMIENTO -> prop.getPpTipoUnidad() == TipoUnidad.PUESTO;
        };
        if (!compatible) {
            throw new DomainException("El tipo de unidad " + prop.getPpTipoUnidad()
                    + " no es compatible con la zona " + zona.getTipo());
        }
        if (zona.getTipo() == TipoZona.EDIFICIO) {
            if (prop.getPpPiso() == null) {
                throw new DomainException("Un apartamento requiere piso");
            }
            if (zona.getPisos() != null
                    && (prop.getPpPiso() < 1 || prop.getPpPiso() > zona.getPisos())) {
                throw new DomainException("El piso " + prop.getPpPiso()
                        + " esta fuera del rango de la torre (1-" + zona.getPisos() + ")");
            }
        }
        prop.validarAtributosFisicos();
    }

    private Integer findPersonaIdByUsuario(String username) {
        return personaRepositoryPort.buscarPorUsuario(username)
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario no encontrado: " + username));
    }
}
