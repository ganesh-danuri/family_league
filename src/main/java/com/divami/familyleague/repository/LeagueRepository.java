package com.divami.familyleague.repository;

import com.divami.familyleague.domain.League;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeagueRepository extends JpaRepository<League, UUID> {

    Optional<League> findByIdAndDeletedFalse(UUID id);

    Page<League> findByDeletedFalse(Pageable pageable);

    // citext name => LIKE is case-insensitive (vision 147: search)
    Page<League> findByNameContainingAndDeletedFalse(String name, Pageable pageable);

    boolean existsByNameAndDeletedFalse(String name);
}
