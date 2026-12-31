package com.tramvuon.api.analysis;

import com.tramvuon.api.ai.AiClient;
import com.tramvuon.api.ai.AiException;
import com.tramvuon.api.storage.ImageStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalysisStorageTest {
    @Mock ImageStorage storage;
    @Mock AnalysisRepository analyses;
    @Mock DiseaseClassRepository classes;
    @Mock AiClient ai;
    @InjectMocks AnalysisService service;

    @Test
    void checksOwnershipBeforeReading() {
        var error = assertThrows(ResponseStatusException.class, () -> service.image(1, 20));
        assertEquals(404, error.getStatusCode().value());
        verify(analyses).findByIdAndUserId(20, 1);
        verifyNoInteractions(storage);
    }

    @Test
    void readsTheStoredPathForTheOwner() {
        String path = ImageStorage.newPath("jpg");
        var file = new ByteArrayResource(new byte[]{4});
        var row = new Analysis(1, null, 3, "upload", path);
        when(analyses.findByIdAndUserId(20, 1)).thenReturn(java.util.Optional.of(row));
        when(storage.load(path)).thenReturn(file);
        assertSame(file, service.image(1, 20));
    }

    @Test
    void cleansUpAfterAiFailure() {
        byte[] data = {1, 2};
        String path = ImageStorage.newPath("jpg");
        when(storage.save(data, "jpg")).thenReturn(path);
        when(ai.analyze(data, "photo.jpg")).thenThrow(new AiException("Unavailable", false));
        var error = assertThrows(ResponseStatusException.class,
                () -> service.analyze(1, null, data, "jpg", "upload"));
        assertEquals(502, error.getStatusCode().value());
        verify(storage).delete(path);
        verifyNoInteractions(analyses);
    }

    @Test
    void cleansUpIfDatabaseReadFailsBeforeTheTransaction() {
        byte[] data = {3};
        String path = ImageStorage.newPath("png");
        when(storage.save(data, "png")).thenReturn(path);
        var failure = new IllegalStateException("DB unavailable");
        when(classes.findAll()).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> service.analyze(1, null, data, "png", "upload")));
        verify(storage).delete(path);
    }
}
