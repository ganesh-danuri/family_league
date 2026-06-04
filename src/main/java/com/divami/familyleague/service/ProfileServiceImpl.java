package com.divami.familyleague.service;

import com.divami.familyleague.domain.User;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.web.dto.ProfileResponse;
import com.divami.familyleague.web.dto.UpdateProfileRequest;
import java.util.UUID;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileServiceImpl implements ProfileService {

    private final UserRepository userRepository;
    private final AuditorAware<UUID> auditorAware;
    private final AvatarStorageService avatarStorage;

    public ProfileServiceImpl(UserRepository userRepository,
                              AuditorAware<UUID> auditorAware,
                              AvatarStorageService avatarStorage) {
        this.userRepository = userRepository;
        this.auditorAware = auditorAware;
        this.avatarStorage = avatarStorage;
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile() {
        return toResponse(currentUser());
    }

    @Override
    @Transactional
    public ProfileResponse updateMyProfile(UpdateProfileRequest request) {
        User user = currentUser();
        // avatar_name is unique (anti-impersonation); only re-check when it actually changes.
        if (!user.getAvatarName().equalsIgnoreCase(request.avatarName())
                && userRepository.existsByAvatarNameAndDeletedFalse(request.avatarName())) {
            throw new DuplicateResourceException("Avatar name already taken: " + request.avatarName());
        }
        user.setAvatarName(request.avatarName());
        return toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public ProfileResponse uploadAvatar(MultipartFile file) {
        User user = currentUser();
        // profile_pic_url now holds the S3 object key, not a URL — presigned on read.
        String key = avatarStorage.upload(user.getId(), file);
        user.setProfilePicUrl(key);
        return toResponse(userRepository.save(user));
    }

    /** Build the response, turning the stored S3 key into a time-limited presigned URL. */
    private ProfileResponse toResponse(User user) {
        return ProfileResponse.from(user, avatarStorage.presignedUrl(user.getProfilePicUrl()));
    }

    private User currentUser() {
        UUID userId = auditorAware.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("No authenticated user"));
        return userRepository.findById(userId)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }
}
