package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.MatchResult;
import com.divami.familyleague.domain.type.PredictedOutcome;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MatchResultResponse(
        Long id,
        Long matchId,
        String predictionTypeCode,
        PredictedOutcome correctOutcome,
        UUID correctPlayerId,
        OffsetDateTime publishedAt) {

    public static MatchResultResponse from(MatchResult r) {
        return new MatchResultResponse(
                r.getId(),
                r.getMatch().getId(),
                r.getPredictionType().getCode(),
                r.getCorrectOutcome(),
                r.getCorrectPlayer() == null ? null : r.getCorrectPlayer().getId(),
                r.getPublishedAt());
    }
}
