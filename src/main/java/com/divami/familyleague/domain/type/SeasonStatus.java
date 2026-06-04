package com.divami.familyleague.domain.type;

/** Maps to the Postgres enum {@code season_status}. Lifecycle: DRAFT -> OPEN -> LOCKED -> CLOSED. */
public enum SeasonStatus {
    DRAFT,
    OPEN,
    LOCKED,
    CLOSED
}
