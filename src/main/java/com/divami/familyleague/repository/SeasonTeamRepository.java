package com.divami.familyleague.repository;

import com.divami.familyleague.domain.SeasonTeam;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeasonTeamRepository extends JpaRepository<SeasonTeam, UUID> {

    Optional<SeasonTeam> findByIdAndDeletedFalse(UUID id);

    Page<SeasonTeam> findBySeason_IdAndDeletedFalse(UUID seasonId, Pageable pageable);

    List<SeasonTeam> findBySeason_IdAndDeletedFalse(UUID seasonId);

    boolean existsBySeason_IdAndTeam_IdAndDeletedFalse(UUID seasonId, UUID teamId);
}
