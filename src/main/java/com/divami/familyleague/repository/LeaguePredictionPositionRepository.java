package com.divami.familyleague.repository;

import com.divami.familyleague.domain.LeaguePredictionPosition;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeaguePredictionPositionRepository extends JpaRepository<LeaguePredictionPosition, Long> {

    List<LeaguePredictionPosition> findByLeaguePrediction_IdAndDeletedFalseOrderByPositionAsc(UUID leaguePredictionId);

    /**
     * Set-based league scoring (D8): every predicted slot in the season is matched against the
     * published standing at the same position; exact-position match earns :points. Touches only
     * is_correct/points_awarded, so the position lock trigger allows it.
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE league_prediction_position lpp
            SET is_correct = (ss.season_team_id = lpp.season_team_id),
                points_awarded = CASE WHEN ss.season_team_id = lpp.season_team_id THEN :points ELSE 0 END
            FROM league_prediction lp, season_standing ss
            WHERE lpp.league_prediction_id = lp.id
              AND ss.season_id = lp.season_id
              AND ss.position = lpp.position
              AND ss.deleted = false
              AND lp.season_id = :seasonId AND lp.deleted = false
              AND lpp.deleted = false
            """, nativeQuery = true)
    int scorePositions(@Param("seasonId") UUID seasonId, @Param("points") short points);
}
