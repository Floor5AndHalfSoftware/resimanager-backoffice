package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.ArchivoAlmacenado;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageAdapterTest {

    @TempDir
    Path tempDir;

    private LocalFileStorageAdapter adapter(long maxSize) {
        return new LocalFileStorageAdapter(tempDir.toString(), maxSize);
    }

    @Test
    void guardaYLeeUnArchivoValido() {
        LocalFileStorageAdapter adapter = adapter(1024);
        byte[] contenido = "contenido".getBytes();

        ArchivoAlmacenado almacenado = adapter.guardar(contenido, "foto.png", "image/png");

        assertThat(almacenado.ruta()).startsWith("gastos/");
        assertThat(almacenado.size()).isEqualTo(contenido.length);
        assertThat(almacenado.sha256()).hasSize(64);
        assertThat(adapter.leer(almacenado.ruta())).isEqualTo(contenido);
    }

    @Test
    void rechazaMimeNoPermitido() {
        LocalFileStorageAdapter adapter = adapter(1024);
        assertThatThrownBy(() -> adapter.guardar("x".getBytes(), "virus.exe", "application/x-msdownload"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("no permitido");
    }

    @Test
    void rechazaArchivoExcedido() {
        LocalFileStorageAdapter adapter = adapter(4);
        assertThatThrownBy(() -> adapter.guardar("12345".getBytes(), "foto.png", "image/png"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("excede");
    }

    @Test
    void rechazaPathTraversal() {
        LocalFileStorageAdapter adapter = adapter(1024);
        assertThatThrownBy(() -> adapter.leer("../../etc/passwd"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("no permitida");
    }

    @Test
    void sanitizaElNombreOriginal() {
        LocalFileStorageAdapter adapter = adapter(1024);
        ArchivoAlmacenado almacenado = adapter.guardar("x".getBytes(), "../foto dañada.png", "image/png");
        assertThat(almacenado.ruta()).doesNotContain("..").doesNotContain(" ");
    }
}
