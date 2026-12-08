package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.LogOperacion;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.domain.port.out.AuditoriaRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Registro de la bitacora de operaciones criticas.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditoriaService {

    private final AuditoriaRepositoryPort auditoriaRepositoryPort;

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String tabla, Object registroId, OperacionAuditoria operacion,
                          Integer usuarioId, String detalle, String ip) {
        LogOperacion log = new LogOperacion();
        log.setTabla(tabla);
        log.setRegistroId(registroId != null ? String.valueOf(registroId) : null);
        log.setOperacion(operacion);
        log.setUsuarioId(usuarioId);
        log.setFecha(OffsetDateTime.now());
        log.setDetalle(detalle);
        log.setIp(ip);
        auditoriaRepositoryPort.guardar(log);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String tabla, Object registroId, OperacionAuditoria operacion, Integer usuarioId) {
        registrar(tabla, registroId, operacion, usuarioId, null, null);
    }
}
