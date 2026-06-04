package com.divami.familyleague.repository;

import com.divami.familyleague.domain.Team;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, UUID> {

    Optional<Team> findByIdAndDeletedFalse(UUID id);

    Page<Team> findByDeletedFalse(Pageable pageable);

    Page<Team> findByCanonicalNameContainingAndDeletedFalse(String name, Pageable pageable);

    boolean existsByCanonicalNameAndDeletedFalse(String canonicalName);
}
