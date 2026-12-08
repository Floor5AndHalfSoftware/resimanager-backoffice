package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.port.in.TarifaUseCase;
import com.resimanager.backoffice.domain.port.out.ConfiguracionTarifaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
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
public class TarifaService implements TarifaUseCase {

    private final ConfiguracionTarifaRepositoryPort configuracionTarifaRepositoryPort;
    private final MonedaRepositoryPort monedaRepositoryPort;
    private final PersonaRepositoryPort personaRepositoryPort;
    private final AuditoriaService auditoriaService;

    @Override
    @Transactional(readOnly = true)
    public List<ConfiguracionTarifa> listarPorAmbito(Integer conjuntoId, Integer zonaId) {
        return configuracionTarifaRepositoryPort.listarPorAmbito(conjuntoId, zonaId);
    }

    @Override
    @Transactional
    public ConfiguracionTarifa crear(Integer conjuntoId, Integer zonaId, Integer monedaId,
                                     BigDecimal cuotaBase, BigDecimal factorArea, BigDecimal factorHabitacion,
                                     BigDecimal tarifaPlataforma, LocalDate vigenciaDesde, LocalDate vigenciaHasta,
                                     String ejecutor, String estacion) {
        monedaRepositoryPort.buscarPorId(monedaId)
                .orElseThrow(() -> new DomainException("Moneda no encontrada con ID: " + monedaId));

        ConfiguracionTarifa nueva = new ConfiguracionTarifa();
        nueva.setConjId(conjuntoId);
        nueva.setZonId(zonaId);
        nueva.setMonedaId(monedaId);
        nueva.setCuotaBase(cuotaBase != null ? cuotaBase : BigDecimal.ZERO);
        nueva.setFactorArea(factorArea != null ? factorArea : BigDecimal.ZERO);
        nueva.setFactorHabitacion(factorHabitacion);
        nueva.setTarifaPlataforma(tarifaPlataforma != null ? tarifaPlataforma : BigDecimal.ZERO);
        nueva.setVigenciaDesde(vigenciaDesde != null ? vigenciaDesde : LocalDate.now());
        nueva.setVigenciaHasta(vigenciaHasta);
        nueva.setSts("A");
        nueva.validar();

        List<ConfiguracionTarifa> existentes =
                configuracionTarifaRepositoryPort.listarPorAmbito(conjuntoId, zonaId);
        if (existentes.stream().anyMatch(t -> t.solapaCon(nueva.getVigenciaDesde(), nueva.getVigenciaHasta()))) {
            throw new DomainException("Ya existe una tarifa que solapa con la vigencia indicada en ese ámbito");
        }

        Integer usuarioId = findPersonaIdByUsuario(ejecutor);
        nueva.setUsrCrea(usuarioId);
        nueva.setFchHorCrea(OffsetDateTime.now());
        nueva.setEstCrea(estacion);
        nueva.setUsrMod(usuarioId);
        nueva.setFchHorMod(OffsetDateTime.now());
        nueva.setEstMod(estacion);

        ConfiguracionTarifa guardada = configuracionTarifaRepositoryPort.guardar(nueva);
        auditoriaService.registrar("ConfiguracionTarifa", guardada.getId(), OperacionAuditoria.INS,
                usuarioId, "Tarifa ambito conjunto=" + conjuntoId + " zona=" + zonaId, estacion);
        return guardada;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConfiguracionTarifa> resolverVigente(Integer conjuntoId, Integer zonaId, LocalDate fecha) {
        return configuracionTarifaRepositoryPort.buscarVigente(conjuntoId, zonaId, fecha);
    }

    @Override
    @Transactional(readOnly = true)
    public ConfiguracionTarifa resolverPara(Propiedad propiedad, LocalDate fecha) {
        if (propiedad.getPpZonId() != null) {
            Optional<ConfiguracionTarifa> porZona = configuracionTarifaRepositoryPort
                    .buscarVigente(propiedad.getPpConjId(), propiedad.getPpZonId(), fecha);
            if (porZona.isPresent()) {
                return porZona.get();
            }
        }
        return configuracionTarifaRepositoryPort.buscarVigente(propiedad.getPpConjId(), null, fecha)
                .orElseThrow(() -> new DomainException("No hay tarifa vigente para la unidad "
                        + propiedad.getPpNumero() + " en la fecha " + fecha));
    }

    private Integer findPersonaIdByUsuario(String username) {
        return personaRepositoryPort.buscarPorUsuario(username)
                .map(com.resimanager.backoffice.domain.model.Persona::getId)
                .orElseThrow(() -> new DomainException("Usuario ejecutor no encontrado: " + username));
    }
}
