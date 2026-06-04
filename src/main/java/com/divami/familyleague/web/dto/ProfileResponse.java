package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.User;
import java.util.UUID;

public record ProfileResponse(UUID id, String email, String avatarName, String profilePicUrl) {

    /**
     * profilePicUrl is the resolved, time-limited presigned URL (the stored value is an S3 key,
     * not a URL — the caller presigns it before building this response).
     */
    public static ProfileResponse from(User user, String profilePicUrl) {
        return new ProfileResponse(user.getId(), user.getEmail(), user.getAvatarName(), profilePicUrl);
    }
}
