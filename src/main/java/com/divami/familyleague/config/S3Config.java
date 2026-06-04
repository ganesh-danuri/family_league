package com.divami.familyleague.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * S3 clients for avatar storage. Credentials resolve via the default provider chain
 * (env vars AWS_ACCESS_KEY_ID/AWS_SECRET_ACCESS_KEY, profile, instance role) — never configured here.
 * S3Presigner mints the time-limited GET URLs returned to clients (the bucket stays private).
 */
@Configuration
public class S3Config {

    private final Region region;

    public S3Config(@Value("${aws.region}") String region) {
        this.region = Region.of(region);
    }

    @Bean
    public S3Client s3Client() {
        return S3Client.builder()
                .region(region)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    @Bean
    public S3Presigner s3Presigner() {
        return S3Presigner.builder()
                .region(region)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }
}
