package com.divami.familyleague.web;

import com.divami.familyleague.service.ProfileService;
import com.divami.familyleague.web.dto.ProfileResponse;
import com.divami.familyleague.web.dto.UpdateProfileRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The authenticated user's own profile (vision 3.2). Identity comes from the JWT, not the path. */
@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public ProfileResponse me() {
        return profileService.getMyProfile();
    }

    @PutMapping("/me")
    public ProfileResponse update(@Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateMyProfile(request);
    }

    /** Upload/replace the profile picture. Multipart field name: "file". */
    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileResponse uploadAvatar(@RequestParam("file") MultipartFile file) {
        return profileService.uploadAvatar(file);
    }
}
