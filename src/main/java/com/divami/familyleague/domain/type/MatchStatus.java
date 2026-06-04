package com.divami.familyleague.domain.type;

/** Maps to the Postgres enum {@code match_status}. */
public enum MatchStatus {
    SCHEDULED,
    POSTPONED,
    PLAYED,
    ABANDONED
}
