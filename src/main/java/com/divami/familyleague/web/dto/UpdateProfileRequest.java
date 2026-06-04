package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Self-service profile edit (vision 3.2): avatar name only. The profile picture is set by uploading
 * a file to POST /api/v1/profile/me/avatar, not by supplying a URL here.
 */
public record UpdateProfileRequest(
        @NotBlank @Size(max = 50) String avatarName) {
}
