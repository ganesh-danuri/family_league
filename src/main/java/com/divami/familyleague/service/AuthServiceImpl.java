package com.divami.familyleague.service;

import com.divami.familyleague.domain.Role;
import com.divami.familyleague.domain.User;
import com.divami.familyleague.domain.UserRole;
import com.divami.familyleague.domain.UserRoleId;
import com.divami.familyleague.domain.type.RoleName;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.repository.RoleRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.repository.UserRoleRepository;
import com.divami.familyleague.security.JwtService;
import com.divami.familyleague.web.dto.AuthResponse;
import com.divami.familyleague.web.dto.LoginRequest;
import com.divami.familyleague.web.dto.RegisterRequest;
import java.util.List;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           UserRoleRepository userRoleRepository, PasswordEncoder passwordEncoder,
                           JwtService jwtService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmailAndDeletedFalse(request.email())) {
            throw new DuplicateResourceException("Email already registered");
        }
        if (userRepository.existsByAvatarNameAndDeletedFalse(request.avatarName())) {
            throw new DuplicateResourceException("Avatar name already taken");
        }
        User user = new User();
        user.setEmail(request.email());
        user.setAvatarName(request.avatarName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user = userRepository.save(user);

        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseThrow(() -> new IllegalStateException("USER role not seeded"));
        UserRole link = new UserRole();
        link.setId(new UserRoleId(user.getId(), userRole.getId()));
        userRoleRepository.save(link);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailAndDeletedFalse(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        List<RoleName> roles = userRoleRepository.findRoleNamesByUserId(user.getId());
        JwtService.IssuedToken issued = jwtService.issue(user, roles);
        return AuthResponse.bearer(issued.token(), issued.expiresAt());
    }
}
