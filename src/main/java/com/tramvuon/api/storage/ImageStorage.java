package com.tramvuon.api.storage;

import org.springframework.core.io.Resource;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

public interface ImageStorage {
    /** Returns the relative image_path stored with the analysis. */
    String save(byte[] data, String extension);

    Resource load(String relative);

    /** Best-effort cleanup of a new image when analysis fails. */
    void delete(String relative);

    // Giữ nguyên định dạng image_path trong PostgreSQL cho cả hai nơi lưu.
    static String newPath(String extension) {
        if (!"jpg".equals(extension) && !"png".equals(extension)) {
            throw new IllegalArgumentException("Invalid extension: " + extension);
        }
        LocalDate day = LocalDate.now();
        return String.format(Locale.ROOT, "%04d/%02d/%02d/%s.%s",
                day.getYear(), day.getMonthValue(), day.getDayOfMonth(), UUID.randomUUID(), extension
        );
    }
}
