package com.tramvuon.api.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Saves uploaded photos on the local disk: {app.storage.dir}/2026/12/16/<uuid>.jpg
 * The DB stores only the RELATIVE path ("2026/12/16/<uuid>.jpg"), so the folder can move later (e.g. to S3 in phase D).
 */
@Service
public class LocalStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalStorageService.class);

    private final Path root;

    public LocalStorageService(@Value("${app.storage.dir}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    /** @param extension "jpg" or "png" */
    public String save(byte[] data, String extension) {
        LocalDate today = LocalDate.now();
        String relative = "%d/%02d/%02d/%s.%s".formatted(
                today.getYear(), today.getMonthValue(), today.getDayOfMonth(), UUID.randomUUID(), extension);
        Path target = resolve(relative);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, data);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save image " + relative, e);
        }
        return relative;
    }

    public Resource load(String relative) {
        return new FileSystemResource(resolve(relative));
    }

    public void delete(String relative) {
        try {
            Files.deleteIfExists(resolve(relative));
        } catch (IOException e) {
            log.warn("Cannot delete image {}: {}", relative, e.getMessage());
        }
    }

    /** Blocks "../" tricks: the result must stay inside the root folder. */
    private Path resolve(String relative) {
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid storage path: " + relative);
        }
        return path;
    }
}
