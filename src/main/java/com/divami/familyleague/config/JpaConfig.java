package com.divami.familyleague.config;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Enables JPA auditing so @CreatedDate/@CreatedBy/@LastModified* populate automatically.
 * The auditor (created_by/updated_by) is the current user's id from the JWT; unauthenticated
 * (system) actions leave those columns null. The date provider returns OffsetDateTime to match
 * the timestamptz audit columns (default provider yields LocalDateTime, which can't convert).
 */
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaConfig {

    @Bean
    public DateTimeProvider auditingDateTimeProvider() {
        return () -> Optional.of(OffsetDateTime.now());
    }

    @Bean
    public AuditorAware<UUID> auditorAware() {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
                return Optional.empty();
            }
            if (auth.getPrincipal() instanceof Jwt jwt && jwt.getSubject() != null) {
                return Optional.of(UUID.fromString(jwt.getSubject()));
            }
            return Optional.empty();
        };
    }
}
