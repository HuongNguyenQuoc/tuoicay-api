package com.tramvuon.api.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class StorageConfigTest {
    @TempDir Path dir;

    private ApplicationContextRunner context() {
        return new ApplicationContextRunner()
                .withUserConfiguration(LocalStorageService.class, S3StorageConfig.class)
                .withPropertyValues("app.storage.dir=" + dir,
                        "app.storage.s3.region=ap-southeast-2",
                        "app.storage.s3.bucket=test-images",
                        "app.storage.s3.owner=123456789012");
    }

    @Test
    void localByDefault() {
        context().run(ctx -> {
            assertThat(ctx.getBean(ImageStorage.class)).isInstanceOf(LocalStorageService.class);
            assertThat(ctx).doesNotHaveBean(S3Client.class);
        });
    }

    @Test
    void selectsS3WhenEnabled() {
        context().withPropertyValues("app.storage.s3.enabled=true").run(ctx -> {
            assertThat(ctx).hasSingleBean(ImageStorage.class);
            assertThat(ctx).doesNotHaveBean(LocalStorageService.class);
            assertThat(ctx.getBean(ImageStorage.class)).isInstanceOf(S3StorageService.class);
            assertThat(ctx).hasSingleBean(S3Client.class);
        });
    }

    @Test
    void ignoresLocalCopyEvenWhenS3ReportsMissingImage() {
        var local = new LocalStorageService(dir.toString());
        String path = local.save(new byte[]{1}, "jpg");
        var client = mock(S3Client.class);
        byte[] remote = {9};
        when(client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), remote))
                .thenThrow(S3Exception.builder().statusCode(404).build());

        context().withPropertyValues("app.storage.s3.enabled=true")
                .withBean("mockS3Client", S3Client.class, () -> client, bean -> bean.setPrimary(true))
                .run(ctx -> {
                    var storage = ctx.getBean(ImageStorage.class);
                    assertThat(storage.load(path).getContentAsByteArray()).isEqualTo(remote);
                    var missing = assertThrows(ResponseStatusException.class, () -> storage.load(path));
                    assertThat(missing.getStatusCode().value()).isEqualTo(404);
                    storage.delete(path);
                    assertThat(local.load(path).getContentAsByteArray()).containsExactly(1);
                });
    }

    @Test
    void explicitlyDisabledIgnoresEmptyS3Settings() {
        context().withPropertyValues("app.storage.s3.enabled=false", "app.storage.s3.bucket=",
                "app.storage.s3.owner=").run(ctx -> {
            assertThat(ctx.getBean(ImageStorage.class)).isInstanceOf(LocalStorageService.class);
            assertThat(ctx).doesNotHaveBean(S3Client.class);
        });
    }

    @Test
    void failsAtStartupForMissingBucketOrInvalidOwner() {
        for (String setting : new String[]{"app.storage.s3.bucket=", "app.storage.s3.owner=123"}) {
            context().withPropertyValues("app.storage.s3.enabled=true", setting).run(ctx -> {
                assertThat(ctx).hasFailed();
                assertThat(ctx.getStartupFailure()).hasRootCauseInstanceOf(IllegalArgumentException.class);
            });
        }
    }
}
