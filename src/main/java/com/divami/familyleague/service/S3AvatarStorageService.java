package com.divami.familyleague.service;

import com.divami.familyleague.exception.InvalidRequestException;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

/** S3-backed avatar storage. Bucket stays private; reads return time-limited presigned GET URLs. */
@Service
public class S3AvatarStorageService implements AvatarStorageService {

    /** Allowed image content types -> file extension. Anything else is rejected with 400. */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final String bucket;
    private final String keyPrefix;
    private final Duration presignExpiry;

    public S3AvatarStorageService(S3Client s3Client,
                                  S3Presigner presigner,
                                  @Value("${aws.s3.bucket}") String bucket,
                                  @Value("${aws.s3.key-prefix}") String keyPrefix,
                                  @Value("${aws.s3.presign-expiry-minutes}") long presignExpiryMinutes) {
        this.s3Client = s3Client;
        this.presigner = presigner;
        this.bucket = bucket;
        this.keyPrefix = keyPrefix;
        this.presignExpiry = Duration.ofMinutes(presignExpiryMinutes);
    }

    @Override
    public String upload(UUID userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidRequestException("No file provided");
        }
        String contentType = file.getContentType();
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new InvalidRequestException(
                    "Unsupported image type: " + contentType + ". Allowed: " + ALLOWED_TYPES.keySet());
        }
        // One object per user (userId-named) — re-uploads overwrite, leaving no orphans.
        String key = keyPrefix + userId + "." + extension;
        try {
            PutObjectRequest put = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .build();
            s3Client.putObject(put, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException e) {
            throw new InvalidRequestException("Could not read uploaded file: " + e.getMessage());
        }
        return key;
    }

    @Override
    public String presignedUrl(String key) {
        if (!StringUtils.hasText(key)) {
            return null;
        }
        GetObjectRequest get = GetObjectRequest.builder().bucket(bucket).key(key).build();
        GetObjectPresignRequest presign = GetObjectPresignRequest.builder()
                .signatureDuration(presignExpiry)
                .getObjectRequest(get)
                .build();
        return presigner.presignGetObject(presign).url().toString();
    }
}
