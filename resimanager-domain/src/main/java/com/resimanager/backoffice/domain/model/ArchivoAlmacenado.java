package com.resimanager.backoffice.domain.model;

/**
 * Referencia a un archivo persistido por el almacenamiento.
 */
public record ArchivoAlmacenado(String ruta, String sha256, long size) {
}
