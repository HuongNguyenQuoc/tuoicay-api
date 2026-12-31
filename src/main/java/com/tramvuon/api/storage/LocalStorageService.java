package com.tramvuon.api.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Stores images under app.storage.dir using the same relative paths as S3. */
@Service
@ConditionalOnProperty(prefix = "app.storage.s3", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LocalStorageService implements ImageStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalStorageService.class);

    private final Path root;

    public LocalStorageService(@Value("${app.storage.dir}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    /** @param extension "jpg" or "png" */
    @Override
    public String save(byte[] data, String extension) {
        String relative = ImageStorage.newPath(extension);
        Path target = resolve(relative);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, data);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save image " + relative, e);
        }
        return relative;
    }

    @Override
    public Resource load(String relative) {
        return new FileSystemResource(resolve(relative));
    }

    @Override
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
