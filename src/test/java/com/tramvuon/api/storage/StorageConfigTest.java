package com.tramvuon.api.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import software.amazon.awssdk.services.s3.S3Client;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class StorageConfigTest {
    @TempDir Path dir;

    private ApplicationContextRunner context() {
        return new ApplicationContextRunner()
                .withUserConfiguration(LocalStorageService.class, S3StorageConfig.class)
                .withPropertyValues("app.storage.dir=" + dir,
                        "app.storage.s3.region=ap-southeast-2",
                        "app.storage.s3.bucket=test-images",
                        "app.storage.s3.owner=123456789012",
                        "app.storage.s3.read-local-first=true");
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
            assertThat(ctx.getBean(ImageStorage.class)).isInstanceOf(S3StorageService.class);
            assertThat(ctx).hasSingleBean(S3Client.class);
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
