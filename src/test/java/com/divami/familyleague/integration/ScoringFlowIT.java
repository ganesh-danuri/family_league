package com.divami.familyleague.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.divami.familyleague.repository.LeaderboardEntryRepository;
import com.divami.familyleague.repository.MatchPredictionRepository;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * End-to-end scoring against real Postgres: predictions submitted before lock, then the admin's
 * set-based scoring UPDATE (D12) and the leaderboard SUM recompute. Verifies the native queries
 * award exactly one point to the correct prediction and aggregate it into the leaderboard.
 */
class ScoringFlowIT extends AbstractPostgresIT {

    @Autowired MatchPredictionRepository matchPredictionRepository;
    @Autowired LeaderboardEntryRepository leaderboardEntryRepository;

    @Test
    void publishResult_scoresCorrectPredictionsAndAggregatesLeaderboard() {
        Seed s = seed(OffsetDateTime.now().plusHours(2)); // window open for submissions

        // user1 predicts HOME (will be correct), user2 predicts AWAY (will be wrong)
        insertPrediction(s, s.user1(), "HOME");
        insertPrediction(s, s.user2(), "AWAY");

        // Window closes, then the admin publishes the WINNER result = HOME.
        jdbc.update("UPDATE match SET prediction_lock_at = ? WHERE id = ?",
                OffsetDateTime.now().minusHours(1), s.matchId());
        jdbc.update("INSERT INTO match_result (match_id, prediction_type_id, correct_outcome, published_by) "
                + "VALUES (?, ?, ?::predicted_outcome, ?)",
                s.matchId(), s.winnerTypeId(), "HOME", s.user1());

        // Set-based scoring (D12): one UPDATE over the match's predictions.
        int scored = matchPredictionRepository.scorePredictions(s.matchId(), s.winnerTypeId(), (short) 1);
        assertThat(scored).isEqualTo(2);

        assertThat(pointsFor(s, s.user1())).isEqualTo(1);
        assertThat(isCorrectFor(s, s.user1())).isTrue();
        assertThat(pointsFor(s, s.user2())).isEqualTo(0);
        assertThat(isCorrectFor(s, s.user2())).isFalse();

        // Leaderboard recompute = SUM(points_awarded) per user.
        leaderboardEntryRepository.recomputeForSeason(s.seasonId());
        assertThat(totalPoints(s, s.user1())).isEqualTo(1);
        assertThat(totalPoints(s, s.user2())).isEqualTo(0);
    }

    private void insertPrediction(Seed s, UUID userId, String outcome) {
        jdbc.update("INSERT INTO match_prediction (season_id, match_id, user_id, prediction_type_id, predicted_outcome) "
                + "VALUES (?, ?, ?, ?, ?::predicted_outcome)",
                s.seasonId(), s.matchId(), userId, s.winnerTypeId(), outcome);
    }

    private int pointsFor(Seed s, UUID userId) {
        return jdbc.queryForObject(
                "SELECT points_awarded FROM match_prediction WHERE match_id = ? AND user_id = ?",
                Integer.class, s.matchId(), userId);
    }

    private boolean isCorrectFor(Seed s, UUID userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT is_correct FROM match_prediction WHERE match_id = ? AND user_id = ?",
                Boolean.class, s.matchId(), userId));
    }

    private int totalPoints(Seed s, UUID userId) {
        return jdbc.queryForObject(
                "SELECT total_points FROM leaderboard_entry WHERE season_id = ? AND user_id = ?",
                Integer.class, s.seasonId(), userId);
    }
}
