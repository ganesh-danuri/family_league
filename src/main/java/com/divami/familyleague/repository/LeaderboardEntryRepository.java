package com.divami.familyleague.repository;

import com.divami.familyleague.domain.LeaderboardEntry;
import com.divami.familyleague.web.dto.LeaderboardRow;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeaderboardEntryRepository extends JpaRepository<LeaderboardEntry, Long> {

    /**
     * Set-based recompute (D12): one upsert recalculates total_points = SUM(points_awarded) across
     * match predictions + league prediction positions for every user in the season. Points are
     * system-computed only — never accepted via the API (vision 125).
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO leaderboard_entry (season_id, user_id, total_points, last_recalc_at)
            SELECT :seasonId, t.user_id, COALESCE(SUM(t.pts), 0), now()
            FROM (
                SELECT user_id, points_awarded::int AS pts
                FROM match_prediction
                WHERE season_id = :seasonId AND deleted = false
                UNION ALL
                SELECT lp.user_id, lpp.points_awarded::int
                FROM league_prediction lp
                JOIN league_prediction_position lpp
                  ON lpp.league_prediction_id = lp.id AND lpp.deleted = false
                WHERE lp.season_id = :seasonId AND lp.deleted = false
            ) t
            GROUP BY t.user_id
            ON CONFLICT (season_id, user_id) WHERE deleted = false
            DO UPDATE SET total_points   = EXCLUDED.total_points,
                          last_recalc_at = EXCLUDED.last_recalc_at,
                          updated_at     = now()
            """, nativeQuery = true)
    int recomputeForSeason(@Param("seasonId") UUID seasonId);

    @Query(value = """
            SELECT new com.divami.familyleague.web.dto.LeaderboardRow(le.user.id, le.user.email, le.totalPoints)
            FROM LeaderboardEntry le
            WHERE le.season.id = :seasonId AND le.deleted = false
            ORDER BY le.totalPoints DESC, le.user.id ASC
            """,
            countQuery = """
            SELECT count(le) FROM LeaderboardEntry le
            WHERE le.season.id = :seasonId AND le.deleted = false
            """)
    Page<LeaderboardRow> leaderboard(@Param("seasonId") UUID seasonId, Pageable pageable);
}
