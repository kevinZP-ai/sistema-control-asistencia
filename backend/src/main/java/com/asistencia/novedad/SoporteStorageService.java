package com.asistencia.novedad;

import com.asistencia.common.exception.BadRequestException;
import com.asistencia.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class SoporteStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024; // 5 MB exactos
    private static final Pattern SAFE_FILENAME = Pattern.compile("^[a-fA-F0-9-]{36}\\.(pdf|jpg|png)$");

    private final Path baseDir;

    public SoporteStorageService(@Value("${app.uploads.dir:./uploads/novedades}") String uploadsDir) {
        this.baseDir = Path.of(uploadsDir).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BadRequestException("El archivo soporte está vacío.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new BadRequestException("El archivo soporte excede el límite máximo de 5 MB.");
        }

        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("No se pudo leer el archivo adjunto.");
        }

        String extension = detectarExtensionPorMagicBytes(bytes);
        if (extension == null) {
            throw new BadRequestException("Tipo de archivo inválido. Solo se aceptan documentos PDF, JPG o PNG reales (máximo 5 MB).");
        }

        String nombreSeguro = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(baseDir);
            Path destino = baseDir.resolve(nombreSeguro).normalize();
            if (!destino.startsWith(baseDir)) {
                throw new BadRequestException("Ruta de archivo inválida.");
            }
            Files.write(destino, bytes);
            return nombreSeguro;
        } catch (IOException e) {
            throw new IllegalStateException("Error al almacenar el soporte documental en el servidor.", e);
        }
    }

    public SoporteCargado cargar(String claveArchivo) {
        if (claveArchivo == null || !SAFE_FILENAME.matcher(claveArchivo).matches()) {
            throw new ResourceNotFoundException("Soporte documental no encontrado.");
        }
        Path archivo = baseDir.resolve(claveArchivo).normalize();
        if (!archivo.startsWith(baseDir) || !Files.exists(archivo)) {
            throw new ResourceNotFoundException("Soporte documental no disponible en almacenamiento.");
        }
        try {
            Resource resource = new UrlResource(archivo.toUri());
            MediaType mediaType = switch (claveArchivo.substring(claveArchivo.lastIndexOf('.') + 1)) {
                case "pdf" -> MediaType.APPLICATION_PDF;
                case "jpg" -> MediaType.IMAGE_JPEG;
                case "png" -> MediaType.IMAGE_PNG;
                default -> MediaType.APPLICATION_OCTET_STREAM;
            };
            return new SoporteCargado(resource, mediaType, claveArchivo);
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("No se pudo cargar el soporte documental.");
        }
    }

    private String detectarExtensionPorMagicBytes(byte[] bytes) {
        if (bytes.length >= 4
                && bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46) {
            return "pdf";
        }
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "png";
        }
        return null;
    }

    public record SoporteCargado(Resource resource, MediaType mediaType, String filename) {}
}
