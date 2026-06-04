package com.divami.familyleague.domain.type;

/** Maps to the Postgres enum {@code answer_kind}. Drives which answer column a prediction uses. */
public enum AnswerKind {
    TEAM_SLOT,
    PLAYER
}
