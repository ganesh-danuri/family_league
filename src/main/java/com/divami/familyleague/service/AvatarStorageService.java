package com.divami.familyleague.service;

import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

/** Stores user avatar images in object storage and mints time-limited read URLs. */
public interface AvatarStorageService {

    /** Validate and upload the image; returns the stored object key (persist this, not a URL). */
    String upload(UUID userId, MultipartFile file);

    /** Time-limited presigned GET URL for a stored key, or null if the key is blank. */
    String presignedUrl(String key);
}
