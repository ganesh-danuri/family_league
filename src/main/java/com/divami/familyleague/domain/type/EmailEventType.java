package com.divami.familyleague.domain.type;

/** Maps to the Postgres enum {@code email_event_type}. */
public enum EmailEventType {
    PREDICTION_REMINDER,
    RESULT_ALERT,
    LEADERBOARD_READY,
    BULK
}
