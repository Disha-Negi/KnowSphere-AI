package com.knowsphere.document.service;

import com.knowsphere.common.exception.BadRequestException;
import com.knowsphere.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE =
            10 * 1024 * 1024; // 10 MB

    private static final String PDF_CONTENT_TYPE =
            "application/pdf";

    private final Path uploadPath =
            Paths.get("uploads").toAbsolutePath().normalize();


    // =========================================================
    // STORE FILE
    // =========================================================

    public String store(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {

            throw new BadRequestException(
                    "File cannot be empty"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {

            throw new BadRequestException(
                    "File size must not exceed 10 MB"
            );
        }

        String originalFileName =
                file.getOriginalFilename();

        if (originalFileName == null ||
                originalFileName.isBlank()) {

            throw new BadRequestException(
                    "File name is required"
            );
        }

        String contentType =
                file.getContentType();

        if (!PDF_CONTENT_TYPE.equalsIgnoreCase(
                contentType
        )) {

            throw new BadRequestException(
                    "Only PDF files are allowed"
            );
        }

        Files.createDirectories(uploadPath);

        String safeFileName =
                UUID.randomUUID() + ".pdf";

        Path destination =
                uploadPath.resolve(safeFileName)
                        .normalize();

        if (!destination.startsWith(uploadPath)) {

            throw new BadRequestException(
                    "Invalid file path"
            );
        }

        try (InputStream inputStream =
                     file.getInputStream()) {

            Files.copy(
                    inputStream,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }

        return destination.toString();
    }


    // =========================================================
    // DELETE FILE
    // =========================================================

    public void delete(String filePath)
            throws IOException {

        if (filePath == null ||
                filePath.isBlank()) {

            return;
        }

        Path path =
                validatePath(filePath);

        Files.deleteIfExists(path);
    }


    // =========================================================
    // LOAD FILE
    // =========================================================

    public byte[] load(String filePath)
            throws IOException {

        if (filePath == null ||
                filePath.isBlank()) {

            throw new BadRequestException(
                    "File path is required"
            );
        }

        Path path =
                validatePath(filePath);

        if (!Files.exists(path)) {

            throw new ResourceNotFoundException(
                    "File not found"
            );
        }

        if (!Files.isRegularFile(path)) {

            throw new BadRequestException(
                    "Invalid file"
            );
        }

        return Files.readAllBytes(path);
    }


    // =========================================================
    // PATH VALIDATION
    // =========================================================

    private Path validatePath(String filePath) {

        Path path =
                Paths.get(filePath)
                        .toAbsolutePath()
                        .normalize();

        if (!path.startsWith(uploadPath)) {

            throw new BadRequestException(
                    "Invalid file path"
            );
        }

        return path;
    }
}