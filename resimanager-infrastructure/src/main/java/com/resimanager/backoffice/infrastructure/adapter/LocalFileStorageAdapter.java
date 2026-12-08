package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.ArchivoAlmacenado;
import com.resimanager.backoffice.domain.port.out.FileStoragePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

/**
 * Almacenamiento local de archivos bajo una raiz configurable.
 * Valida tipo MIME, tamano y previene path traversal.
 */
@Component
public class LocalFileStorageAdapter implements FileStoragePort {

    private static final Set<String> MIMES_PERMITIDOS = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf");

    private final Path root;
    private final long maxSizeBytes;

    public LocalFileStorageAdapter(
            @Value("${app.storage.root:./storage}") String root,
            @Value("${app.storage.max-size-bytes:10485760}") long maxSizeBytes) {
        this.root = Paths.get(root).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
        try {
            Files.createDirectories(this.root);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear la raiz de almacenamiento: " + this.root, e);
        }
    }

    @Override
    public ArchivoAlmacenado guardar(byte[] contenido, String nombreOriginal, String mime) {
        if (contenido == null || contenido.length == 0) {
            throw new DomainException("El archivo esta vacio");
        }
        if (contenido.length > maxSizeBytes) {
            throw new DomainException("El archivo excede el tamano maximo permitido");
        }
        if (mime == null || !MIMES_PERMITIDOS.contains(mime.toLowerCase())) {
            throw new DomainException("Tipo de archivo no permitido: " + mime);
        }

        String nombreSeguro = sanitizarNombre(nombreOriginal);
        String relativa = "gastos/" + UUID.randomUUID() + "-" + nombreSeguro;
        Path destino = resolverSeguro(relativa);

        try {
            Files.createDirectories(destino.getParent());
            Files.copy(new java.io.ByteArrayInputStream(contenido), destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el archivo", e);
        }

        return new ArchivoAlmacenado(relativa, sha256Hex(contenido), contenido.length);
    }

    @Override
    public byte[] leer(String ruta) {
        Path archivo = resolverSeguro(ruta);
        if (!Files.exists(archivo)) {
            throw new DomainException("Archivo no encontrado: " + ruta);
        }
        try {
            return Files.readAllBytes(archivo);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo", e);
        }
    }

    @Override
    public void eliminar(String ruta) {
        try {
            Files.deleteIfExists(resolverSeguro(ruta));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo eliminar el archivo", e);
        }
    }

    private Path resolverSeguro(String rutaRelativa) {
        if (rutaRelativa == null || rutaRelativa.isBlank()) {
            throw new DomainException("La ruta del archivo es obligatoria");
        }
        Path destino = root.resolve(rutaRelativa).normalize();
        if (!destino.startsWith(root)) {
            throw new DomainException("Ruta de archivo no permitida");
        }
        return destino;
    }

    private String sanitizarNombre(String nombreOriginal) {
        if (nombreOriginal == null || nombreOriginal.isBlank()) {
            return "archivo";
        }
        String base = Paths.get(nombreOriginal).getFileName().toString();
        String limpio = base.replaceAll("[^A-Za-z0-9._-]", "_");
        return limpio.isBlank() ? "archivo" : limpio;
    }

    private String sha256Hex(byte[] contenido) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(contenido));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
