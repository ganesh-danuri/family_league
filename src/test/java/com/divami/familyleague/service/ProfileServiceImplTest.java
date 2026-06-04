package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.User;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.web.dto.ProfileResponse;
import com.divami.familyleague.web.dto.UpdateProfileRequest;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class ProfileServiceImplTest {

    @Mock UserRepository userRepository;
    @Mock AuditorAware<UUID> auditorAware;
    @Mock AvatarStorageService avatarStorage;

    private final UUID userId = UUID.randomUUID();

    private ProfileServiceImpl service() {
        return new ProfileServiceImpl(userRepository, auditorAware, avatarStorage);
    }

    private User user(String avatar) {
        User u = new User();
        u.setId(userId);
        u.setEmail("alice@ex.com");
        u.setAvatarName(avatar);
        return u;
    }

    @Test
    void getMyProfile_returnsCurrentUser() {
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user("Alice")));
        ProfileResponse res = service().getMyProfile();
        assertThat(res.avatarName()).isEqualTo("Alice");
        assertThat(res.email()).isEqualTo("alice@ex.com");
    }

    @Test
    void updateMyProfile_changesAvatar() {
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user("Alice")));
        when(userRepository.existsByAvatarNameAndDeletedFalse("Ace")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        ProfileResponse res = service().updateMyProfile(new UpdateProfileRequest("Ace"));

        assertThat(res.avatarName()).isEqualTo("Ace");
    }

    @Test
    void uploadAvatar_storesKeyAndReturnsPresignedUrl() {
        MultipartFile file = new MockMultipartFile("file", "p.png", "image/png", new byte[]{1, 2, 3});
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user("Alice")));
        when(avatarStorage.upload(userId, file)).thenReturn("avatars/" + userId + ".png");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(avatarStorage.presignedUrl("avatars/" + userId + ".png")).thenReturn("https://signed/url");

        ProfileResponse res = service().uploadAvatar(file);

        assertThat(res.profilePicUrl()).isEqualTo("https://signed/url");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void updateMyProfile_sameAvatarDifferentCase_skipsUniquenessCheck() {
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user("Alice")));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        service().updateMyProfile(new UpdateProfileRequest("alice"));

        verify(userRepository, never()).existsByAvatarNameAndDeletedFalse(any());
    }

    @Test
    void updateMyProfile_avatarTaken_throws() {
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user("Alice")));
        when(userRepository.existsByAvatarNameAndDeletedFalse("Taken")).thenReturn(true);

        assertThatThrownBy(() -> service().updateMyProfile(new UpdateProfileRequest("Taken")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void currentUser_deletedOrMissing_throws() {
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().getMyProfile()).isInstanceOf(ResourceNotFoundException.class);
    }
}
