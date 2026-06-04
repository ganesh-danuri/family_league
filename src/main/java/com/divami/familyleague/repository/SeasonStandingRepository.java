package com.divami.familyleague.repository;

import com.divami.familyleague.domain.SeasonStanding;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeasonStandingRepository extends JpaRepository<SeasonStanding, Long> {

    List<SeasonStanding> findBySeason_IdAndDeletedFalseOrderByPositionAsc(UUID seasonId);
}
