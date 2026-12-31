package com.tramvuon.api.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.regex.Pattern;

final class S3StorageService implements ImageStorage {
    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);
    private static final Pattern IMAGE = Pattern.compile(
            "[0-9]{4}/[0-9]{2}/[0-9]{2}/[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}[.](jpg|png)");

    private final S3Client client;
    private final LocalStorageService local;
    private final String bucket;
    private final String owner;
    private final boolean readLocalFirst;

    S3StorageService(S3Client client, LocalStorageService local, String bucket,
                     String owner, boolean readLocalFirst) {
        if (bucket.isBlank() || !owner.matches("[0-9]{12}")) {
            throw new IllegalArgumentException("Check S3_BUCKET and S3_EXPECTED_OWNER");
        }
        this.client = client;
        this.local = local;
        this.bucket = bucket;
        this.owner = owner;
        this.readLocalFirst = readLocalFirst;
    }

    private static String key(String path) {
        if (path == null || !IMAGE.matcher(path).matches()) {
            throw new IllegalArgumentException("Invalid image path");
        }
        return "uploads/" + path;
    }

    @Override
    public String save(byte[] data, String extension) {
        String path = ImageStorage.newPath(extension);
        var request = PutObjectRequest.builder().bucket(bucket).expectedBucketOwner(owner)
                .key(key(path)).contentType(extension.equals("png") ? "image/png" : "image/jpeg")
                .build();
        try {
            client.putObject(request, RequestBody.fromBytes(data));
            return path;
        } catch (SdkException e) {
            throw storageError("save", e);
        }
    }

    @Override
    public Resource load(String path) {
        String objectKey = key(path);
        if (readLocalFirst) {
            Resource file = local.load(path);
            if (file.exists()) return file;
        }
        var request = GetObjectRequest.builder().bucket(bucket).expectedBucketOwner(owner)
                .key(objectKey).build();
        try {
            byte[] data = client.getObjectAsBytes(request).asByteArray();
            // MediaTypeFactory trong AnalysisController cần đuôi file.
            return new ByteArrayResource(data) {
                @Override
                public String getFilename() {
                    return path.substring(path.lastIndexOf('/') + 1);
                }
            };
        } catch (SdkException e) {
            if (e instanceof S3Exception s3 && s3.statusCode() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image file not found", e);
            }
            throw storageError("load", e);
        }
    }

    private static ResponseStatusException storageError(String operation, SdkException cause) {
        // A 403 can mean either missing permissions or a missing object without ListBucket.
        String reason = cause instanceof S3Exception s3
                ? "HTTP " + s3.statusCode() + ", request ID " + s3.requestId()
                : cause.getClass().getSimpleName();
        log.warn("Cannot {} image in S3: {}", operation, reason);
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Image storage unavailable", cause);
    }

    @Override
    public void delete(String path) {
        // Giữ lại lỗi AI hoặc DB gốc khi việc dọn ảnh thất bại.
        try {
            client.deleteObject(DeleteObjectRequest.builder().bucket(bucket)
                    .expectedBucketOwner(owner).key(key(path)).build());
        } catch (SdkException e) {
            log.warn("Cannot clean up image {} ({})", path, e.getClass().getSimpleName());
        }
    }
}
