package com.resimanager.backoffice.domain.port.out;

import com.resimanager.backoffice.domain.model.ArchivoAlmacenado;

/**
 * Puerto de salida para almacenar y recuperar archivos binarios (soportes).
 */
public interface FileStoragePort {

    ArchivoAlmacenado guardar(byte[] contenido, String nombreOriginal, String mime);

    byte[] leer(String ruta);

    void eliminar(String ruta);
}
