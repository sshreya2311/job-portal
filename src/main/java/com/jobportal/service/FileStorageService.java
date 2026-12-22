package com.jobportal.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final Path root;

    public FileStorageService(@Value("${app.upload.dir}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();

        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload directory: " + root, e);
        }
    }

    /**
     * Validates the file, saves it and returns the stored file name.
     */
    public String storePdf(MultipartFile file) {
        validatePdf(file);

        String storedName = UUID.randomUUID() + ".pdf";
        Path target = root.resolve(storedName).normalize();

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        } catch (IOException e) {
            log.error("Failed to store resume", e);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not store the resume"
            );
        }

        return storedName;
    }

    /**
     * Returns a stored file for download.
     */
    public Resource load(String storedName) {
        Path target = root.resolve(storedName).normalize();

        if (!target.startsWith(root) || !Files.isReadable(target)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Resume file not found"
            );
        }

        return new FileSystemResource(target);
    }

    /**
     * Returns the full path of a stored resume.
     * Used by MatchService to extract text from the PDF.
     */
    public Path getStoredFilePath(String storedName) {
        Path target = root.resolve(storedName).normalize();

        if (!target.startsWith(root) || !Files.isReadable(target)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Resume file not found"
            );
        }

        return target;
    }

    /**
     * Best-effort cleanup when the database save fails.
     */
    public void delete(String storedName) {
        if (storedName == null) {
            return;
        }

        try {
            Path target = root.resolve(storedName).normalize();

            if (target.startsWith(root)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException e) {
            log.warn("Could not delete file {}", storedName, e);
        }
    }

    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Resume file is required"
            );
        }

        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Resume must be 5 MB or smaller"
            );
        }

        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Only PDF resumes are accepted"
            );
        }

        // Verify PDF magic bytes because Content-Type is client-controlled.
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(PDF_MAGIC.length);

            if (!java.util.Arrays.equals(header, PDF_MAGIC)) {
                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "File is not a valid PDF"
                );
            }
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Could not read the uploaded file"
            );
        }
    }
}
