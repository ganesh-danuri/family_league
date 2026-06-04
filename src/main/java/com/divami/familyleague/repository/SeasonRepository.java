package com.divami.familyleague.repository;

import com.divami.familyleague.domain.Season;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeasonRepository extends JpaRepository<Season, UUID> {

    Optional<Season> findByIdAndDeletedFalse(UUID id);

    Page<Season> findByLeague_IdAndDeletedFalse(UUID leagueId, Pageable pageable);

    boolean existsByLeague_IdAndNameAndDeletedFalse(UUID leagueId, String name);
}
