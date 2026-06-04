package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Role;
import com.divami.familyleague.domain.User;
import com.divami.familyleague.domain.UserRole;
import com.divami.familyleague.domain.type.RoleName;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.repository.RoleRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.repository.UserRoleRepository;
import com.divami.familyleague.security.JwtService;
import com.divami.familyleague.web.dto.AuthResponse;
import com.divami.familyleague.web.dto.LoginRequest;
import com.divami.familyleague.web.dto.RegisterRequest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock UserRoleRepository userRoleRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;

    private AuthServiceImpl service() {
        return new AuthServiceImpl(userRepository, roleRepository, userRoleRepository, passwordEncoder, jwtService);
    }

    private RegisterRequest reg() {
        return new RegisterRequest("alice@ex.com", "password123", "Alice");
    }

    @Test
    void register_hashesPassword_andLinksUserRole() {
        when(userRepository.existsByEmailAndDeletedFalse("alice@ex.com")).thenReturn(false);
        when(userRepository.existsByAvatarNameAndDeletedFalse("Alice")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("HASHED");
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        Role role = new Role();
        role.setId((short) 2);
        role.setName(RoleName.USER);
        when(roleRepository.findByName(RoleName.USER)).thenReturn(Optional.of(role));

        service().register(reg());

        verify(passwordEncoder).encode("password123");
        verify(userRoleRepository).save(any(UserRole.class));
    }

    @Test
    void register_duplicateEmail_throws() {
        when(userRepository.existsByEmailAndDeletedFalse("alice@ex.com")).thenReturn(true);
        assertThatThrownBy(() -> service().register(reg())).isInstanceOf(DuplicateResourceException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_duplicateAvatar_throws() {
        when(userRepository.existsByEmailAndDeletedFalse("alice@ex.com")).thenReturn(false);
        when(userRepository.existsByAvatarNameAndDeletedFalse("Alice")).thenReturn(true);
        assertThatThrownBy(() -> service().register(reg())).isInstanceOf(DuplicateResourceException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_returnsToken() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("alice@ex.com");
        user.setPasswordHash("HASHED");
        when(userRepository.findByEmailAndDeletedFalse("alice@ex.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "HASHED")).thenReturn(true);
        when(userRoleRepository.findRoleNamesByUserId(user.getId())).thenReturn(List.of(RoleName.USER));
        when(jwtService.issue(eq(user), any()))
                .thenReturn(new JwtService.IssuedToken("jwt", Instant.parse("2026-01-01T00:00:00Z")));

        AuthResponse res = service().login(new LoginRequest("alice@ex.com", "password123"));

        assertThat(res.token()).isEqualTo("jwt");
        assertThat(res.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void login_unknownEmail_throwsBadCredentials() {
        when(userRepository.findByEmailAndDeletedFalse("x@ex.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().login(new LoginRequest("x@ex.com", "p")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void login_wrongPassword_throwsBadCredentials() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setPasswordHash("HASHED");
        when(userRepository.findByEmailAndDeletedFalse("alice@ex.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("bad", "HASHED")).thenReturn(false);
        assertThatThrownBy(() -> service().login(new LoginRequest("alice@ex.com", "bad")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void login_oauthOnlyUserWithNullHash_throwsBadCredentials() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setPasswordHash(null);
        when(userRepository.findByEmailAndDeletedFalse("alice@ex.com")).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> service().login(new LoginRequest("alice@ex.com", "p")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
