package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.model.TasaCambio;
import com.resimanager.backoffice.domain.port.in.MonedaUseCase;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.TasaCambioRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MonedaService implements MonedaUseCase {

    private final MonedaRepositoryPort monedaRepositoryPort;
    private final TasaCambioRepositoryPort tasaCambioRepositoryPort;
    private final PersonaRepositoryPort personaRepositoryPort;

    @Override
    @Transactional(readOnly = true)
    public List<Moneda> listarMonedas() {
        return monedaRepositoryPort.listarActivas();
    }

    @Override
    @Transactional
    public Moneda crearMoneda(String codIso, String nombre, String simbolo, String tipo,
                              String ejecutor, String estacion) {
        if (codIso == null || codIso.isBlank()) {
            throw new DomainException("El codigo ISO de la moneda es obligatorio");
        }
        if (monedaRepositoryPort.buscarPorCodigo(codIso.trim().toUpperCase()).isPresent()) {
            throw new DomainException("La moneda ya existe: " + codIso);
        }
        Integer usuarioId = findPersonaIdByUsuario(ejecutor);

        Moneda moneda = new Moneda();
        moneda.setCodIso(codIso.trim().toUpperCase());
        moneda.setNombre(nombre);
        moneda.setSimbolo(simbolo);
        moneda.setTipo(tipo != null ? tipo : "L");
        moneda.setSts("A");
        moneda.setUsrCrea(usuarioId);
        moneda.setFchHorCrea(OffsetDateTime.now());
        moneda.setEstCrea(estacion);
        moneda.setUsrMod(usuarioId);
        moneda.setFchHorMod(OffsetDateTime.now());
        moneda.setEstMod(estacion);
        return monedaRepositoryPort.guardar(moneda);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TasaCambio> listarTasas() {
        return tasaCambioRepositoryPort.listarActivas();
    }

    @Override
    @Transactional
    public TasaCambio registrarTasa(Integer origenMonedaId, Integer destinoMonedaId, BigDecimal tasa,
                                    OffsetDateTime vigenciaDesde, OffsetDateTime vigenciaHasta,
                                    String ejecutor, String estacion) {
        if (origenMonedaId == null || destinoMonedaId == null) {
            throw new DomainException("Debe indicar la moneda de origen y destino");
        }
        if (origenMonedaId.equals(destinoMonedaId)) {
            throw new DomainException("La moneda de origen y destino deben ser distintas");
        }
        if (tasa == null || tasa.signum() <= 0) {
            throw new DomainException("La tasa de cambio debe ser mayor a cero");
        }
        monedaRepositoryPort.buscarPorId(origenMonedaId)
                .orElseThrow(() -> new DomainException("Moneda de origen no encontrada: " + origenMonedaId));
        monedaRepositoryPort.buscarPorId(destinoMonedaId)
                .orElseThrow(() -> new DomainException("Moneda de destino no encontrada: " + destinoMonedaId));
        if (vigenciaDesde == null) {
            throw new DomainException("La vigencia desde es obligatoria");
        }
        if (vigenciaHasta != null && vigenciaHasta.isBefore(vigenciaDesde)) {
            throw new DomainException("La vigencia hasta no puede ser anterior a la vigencia desde");
        }
        Integer usuarioId = findPersonaIdByUsuario(ejecutor);

        TasaCambio entity = new TasaCambio();
        entity.setOrigenMonedaId(origenMonedaId);
        entity.setDestinoMonedaId(destinoMonedaId);
        entity.setTasa(tasa);
        entity.setVigenciaDesde(vigenciaDesde);
        entity.setVigenciaHasta(vigenciaHasta);
        entity.setSts("A");
        entity.setUsrCrea(usuarioId);
        entity.setFchHorCrea(OffsetDateTime.now());
        entity.setEstCrea(estacion);
        entity.setUsrMod(usuarioId);
        entity.setFchHorMod(OffsetDateTime.now());
        entity.setEstMod(estacion);
        return tasaCambioRepositoryPort.guardar(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal resolverTasa(Integer origenMonedaId, Integer destinoMonedaId, OffsetDateTime fecha) {
        if (origenMonedaId == null || destinoMonedaId == null) {
            throw new DomainException("Debe indicar la moneda de origen y destino");
        }
        if (origenMonedaId.equals(destinoMonedaId)) {
            return BigDecimal.ONE;
        }
        OffsetDateTime momento = fecha != null ? fecha : OffsetDateTime.now();
        return tasaCambioRepositoryPort.buscarVigente(origenMonedaId, destinoMonedaId, momento)
                .map(TasaCambio::getTasa)
                .orElseThrow(() -> new DomainException(
                        "No existe tasa de cambio vigente para el par " + origenMonedaId + "->" + destinoMonedaId));
    }

    private Integer findPersonaIdByUsuario(String username) {
        return personaRepositoryPort.buscarPorUsuario(username)
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + username));
    }
}
