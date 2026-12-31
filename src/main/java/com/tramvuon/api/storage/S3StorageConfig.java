package com.tramvuon.api.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "app.storage.s3", name = "enabled", havingValue = "true")
class S3StorageConfig {

    @Bean(destroyMethod = "close")
    S3Client s3Client(@Value("${app.storage.s3.region}") String region) {
        // Dùng chuỗi xác thực mặc định của SDK, không ghi khóa trong source.
        return S3Client.builder()
                .region(Region.of(region))
                .overrideConfiguration(c -> c.apiCallTimeout(Duration.ofSeconds(60))
                        .apiCallAttemptTimeout(Duration.ofSeconds(25)))
                .build();
    }

    @Bean
    @Primary
    ImageStorage s3ImageStorage(S3Client client, LocalStorageService local,
                                @Value("${app.storage.s3.bucket}") String bucket,
                                @Value("${app.storage.s3.owner}") String owner,
                                @Value("${app.storage.s3.read-local-first}") boolean readLocalFirst) {
        return new S3StorageService(client, local, bucket, owner, readLocalFirst);
    }
}
