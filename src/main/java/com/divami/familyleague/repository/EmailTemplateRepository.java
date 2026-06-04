package com.divami.familyleague.repository;

import com.divami.familyleague.domain.EmailTemplate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailTemplateRepository extends JpaRepository<EmailTemplate, Integer> {

    Optional<EmailTemplate> findByCodeAndDeletedFalse(String code);
}
