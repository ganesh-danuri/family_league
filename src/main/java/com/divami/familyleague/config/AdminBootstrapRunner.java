package com.divami.familyleague.config;

import com.divami.familyleague.domain.Role;
import com.divami.familyleague.domain.User;
import com.divami.familyleague.domain.UserRole;
import com.divami.familyleague.domain.UserRoleId;
import com.divami.familyleague.domain.type.RoleName;
import com.divami.familyleague.repository.RoleRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.repository.UserRoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Provisions the single bootstrap admin from env vars on startup (idempotent).
 * Credentials live in .env (gitignored), never in the repo (vision line 139).
 * Runtime admin creation is intentionally not offered (bootstrap-only); admin is not self-propagating.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String avatarName;

    public AdminBootstrapRunner(UserRepository userRepository, RoleRepository roleRepository,
                                UserRoleRepository userRoleRepository, PasswordEncoder passwordEncoder,
                                @Value("${bootstrap.admin.email:}") String email,
                                @Value("${bootstrap.admin.password:}") String password,
                                @Value("${bootstrap.admin.avatar-name:Administrator}") String avatarName) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.avatarName = avatarName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            log.info("Bootstrap admin not configured (set BOOTSTRAP_ADMIN_EMAIL/PASSWORD); skipping.");
            return;
        }
        if (userRoleRepository.existsByRoleName(RoleName.ADMIN)) {
            log.info("An admin already exists; bootstrap skipped.");
            return;
        }
        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role not seeded"));

        User admin = new User();
        admin.setEmail(email);
        admin.setAvatarName(avatarName);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin = userRepository.save(admin);

        UserRole link = new UserRole();
        link.setId(new UserRoleId(admin.getId(), adminRole.getId()));
        userRoleRepository.save(link);

        log.info("Bootstrap admin created: {}", email);
    }
}
