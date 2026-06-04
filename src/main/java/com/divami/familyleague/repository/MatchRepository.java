package com.divami.familyleague.repository;

import com.divami.familyleague.domain.Match;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByIdAndDeletedFalse(Long id);

    boolean existsByIdAndDeletedFalse(Long id);

    Page<Match> findBySeason_IdAndDeletedFalse(UUID seasonId, Pageable pageable);

    /** Earliest match start in a season; null if the season has no schedule yet (drives the league lock). */
    @Query("select min(m.startTime) from Match m where m.season.id = :seasonId and m.deleted = false")
    OffsetDateTime findEarliestStartBySeason(@Param("seasonId") UUID seasonId);

    /**
     * Ids of scheduled matches whose prediction window closes within the reminder lead window.
     * Native: status is a native PG enum (match_status); a JPQL enum literal would cast to the wrong
     * type name ("matchstatus"), so cast explicitly to match_status here.
     */
    @Query(value = """
            SELECT id FROM match
            WHERE deleted = false
              AND status = 'SCHEDULED'::match_status
              AND prediction_lock_at > :from AND prediction_lock_at <= :to
            """, nativeQuery = true)
    List<Long> findIdsLockingBetween(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);
}
