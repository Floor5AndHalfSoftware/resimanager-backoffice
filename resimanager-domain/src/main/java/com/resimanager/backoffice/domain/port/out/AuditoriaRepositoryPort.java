package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.LogOperacion;

/**
 * Puerto de salida para persistir la bitacora de operaciones.
 */
public interface AuditoriaRepositoryPort {

    LogOperacion guardar(LogOperacion log);
}
