package com.divami.familyleague.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;

/**
 * Verifies the DB-level prediction-lock trigger (vision 124) — the guarantee behind the app-layer
 * check. Only a real Postgres runs the trigger, so this is an integration test.
 */
class PredictionLockTriggerIT extends AbstractPostgresIT {

    @Test
    void insertBeforeLock_succeeds() {
        Seed s = seed(OffsetDateTime.now().plusHours(2)); // window still open

        int rows = jdbc.update(
                "INSERT INTO match_prediction (season_id, match_id, user_id, prediction_type_id, predicted_outcome) "
                + "VALUES (?, ?, ?, ?, ?::predicted_outcome)",
                s.seasonId(), s.matchId(), s.user1(), s.winnerTypeId(), "HOME");

        assertThat(rows).isEqualTo(1);
    }

    @Test
    void insertAfterLock_isRejectedByTrigger() {
        Seed s = seed(OffsetDateTime.now().minusHours(1)); // window already closed

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO match_prediction (season_id, match_id, user_id, prediction_type_id, predicted_outcome) "
                + "VALUES (?, ?, ?, ?, ?::predicted_outcome)",
                s.seasonId(), s.matchId(), s.user1(), s.winnerTypeId(), "HOME"))
                .isInstanceOf(DataAccessException.class)
                .hasStackTraceContaining("prediction window closed");
    }
}
