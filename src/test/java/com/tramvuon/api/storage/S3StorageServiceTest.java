package com.tramvuon.api.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class S3StorageServiceTest {
    private final S3Client client = mock(S3Client.class);
    private final LocalStorageService local;
    private final ImageStorage storage;
    private final Path directory;
    private final byte[] bytes = {1, 2, 3};
    private final String owner = "123456789012";

    S3StorageServiceTest(@TempDir Path dir) {
        directory = dir;
        local = new LocalStorageService(dir.toString());
        storage = new S3StorageService(client, local, "test-images", owner, true);
    }

    @Test
    void keepsOldFilesLocal() throws IOException {
        String path = local.save(bytes, "jpg");
        assertArrayEquals(bytes, storage.load(path).getContentAsByteArray());
        verifyNoInteractions(client);
    }

    @Test
    void savesToUploadsAndDeletesTheSameKey() throws IOException {
        String path = storage.save(bytes, "jpg");
        assertFalse(path.startsWith("uploads/"));
        var request = ArgumentCaptor.forClass(PutObjectRequest.class);
        var body = ArgumentCaptor.forClass(RequestBody.class);
        verify(client).putObject(request.capture(), body.capture());
        assertEquals("test-images", request.getValue().bucket());
        try (var input = body.getValue().contentStreamProvider().newStream()) {
            assertArrayEquals(bytes, input.readAllBytes());
        }
        assertEquals("uploads/" + path, request.getValue().key());
        assertEquals(owner, request.getValue().expectedBucketOwner());
        assertEquals("image/jpeg", request.getValue().contentType());
        storage.delete(path);
        verify(client).deleteObject(DeleteObjectRequest.builder().bucket("test-images")
                .expectedBucketOwner(owner).key("uploads/" + path).build());
    }

    @Test
    void servesPngAndPreservesTheFilename() throws IOException {
        String path = ImageStorage.newPath("png");
        when(client.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(
                ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), bytes));
        var file = storage.load(path);
        verify(client).getObjectAsBytes(GetObjectRequest.builder().bucket("test-images")
                .expectedBucketOwner(owner).key("uploads/" + path).build());
        assertEquals(MediaType.IMAGE_PNG, MediaTypeFactory.getMediaType(file).orElseThrow());
        assertArrayEquals(bytes, file.getContentAsByteArray());
    }

    @Test
    void rejectsUnsafePaths() {
        assertThrows(IllegalArgumentException.class, () -> storage.load("../anything.jpg"));
        assertThrows(IllegalArgumentException.class, () -> storage.delete("uploads/" + ImageStorage.newPath("jpg")));
        assertThrows(IllegalArgumentException.class, () -> storage.save(bytes, "gif"));
        verifyNoInteractions(client);
    }

    @Test
    void distinguishesMissingFilesAndAccessErrors() {
        String path = ImageStorage.newPath("jpg");
        when(client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(S3Exception.builder().statusCode(404).build())
                .thenThrow(S3Exception.builder().statusCode(403).build());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> storage.load(path)).getStatusCode().value());
        var unavailable = assertThrows(ResponseStatusException.class, () -> storage.load(path));
        assertEquals(502, unavailable.getStatusCode().value());
        assertEquals(403, ((S3Exception) unavailable.getCause()).statusCode());
    }

    @Test
    void canReadOnlyFromS3WithoutDeletingTheLocalCopy() throws IOException {
        String path = local.save(bytes, "png");
        var remoteOnly = new S3StorageService(client, local, "test-images", owner, false);
        byte[] remote = {9};
        when(client.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(
                ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), remote));
        assertArrayEquals(remote, remoteOnly.load(path).getContentAsByteArray());
        remoteOnly.delete(path);
        assertTrue(local.load(path).exists());
    }

    @Test
    void failedUploadDoesNotFallBackToLocalAndCleanupDoesNotMaskErrors() throws IOException {
        var denied = S3Exception.builder().statusCode(403).build();
        when(client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenThrow(denied);
        assertEquals(502, assertThrows(ResponseStatusException.class,
                () -> storage.save(bytes, "png")).getStatusCode().value());
        try (var entries = java.nio.file.Files.list(directory)) {
            assertTrue(entries.findAny().isEmpty());
        }
        when(client.deleteObject(any(DeleteObjectRequest.class))).thenThrow(denied);
        assertDoesNotThrow(() -> storage.delete(ImageStorage.newPath("png")));
    }
}
