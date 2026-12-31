package com.tramvuon.api.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalStorageServiceTest {
    @Test
    void roundTripUsesRelativePathsAndDoesNotOverwriteOtherPhotos(@TempDir Path dir) throws IOException {
        ImageStorage storage = new LocalStorageService(dir.toString());
        byte[] data = {5, 6, 7};
        String first = storage.save(data, "jpg");
        String second = storage.save(data, "jpg");
        assertNotEquals(first, second);
        assertTrue(first.matches("[0-9]{4}/[0-9]{2}/[0-9]{2}/[a-f0-9-]{36}[.]jpg"));
        assertArrayEquals(data, storage.load(first).getContentAsByteArray());

        storage.delete(first);
        storage.delete(first);
        assertFalse(storage.load(first).exists());
        assertTrue(storage.load(second).exists());
    }

    @Test
    void rejectsTraversalAndInvalidExtensions(@TempDir Path dir) {
        ImageStorage storage = new LocalStorageService(dir.toString());
        assertThrows(IllegalArgumentException.class, () -> storage.load("../private.txt"));
        assertThrows(IllegalArgumentException.class, () -> storage.delete("../private.txt"));
        assertThrows(IllegalArgumentException.class, () -> storage.save(new byte[]{1}, "pdf"));
        assertThrows(IllegalArgumentException.class, () -> ImageStorage.newPath(null));
    }
}
