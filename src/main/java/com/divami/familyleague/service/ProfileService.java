package com.divami.familyleague.service;

import com.divami.familyleague.web.dto.ProfileResponse;
import com.divami.familyleague.web.dto.UpdateProfileRequest;
import org.springframework.web.multipart.MultipartFile;

/** Self-service profile read/update for the authenticated user (vision 3.2). */
public interface ProfileService {

    ProfileResponse getMyProfile();

    ProfileResponse updateMyProfile(UpdateProfileRequest request);

    /** Upload a new profile picture to object storage and persist its key. */
    ProfileResponse uploadAvatar(MultipartFile file);
}
