package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.MatchPrediction;
import com.divami.familyleague.domain.type.PredictedOutcome;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MatchPredictionResponse(
        Long id,
        Long matchId,
        UUID userId,
        String avatarName,
        String predictionTypeCode,
        PredictedOutcome outcome,
        UUID playerId,
        OffsetDateTime createdAt) {

    public static MatchPredictionResponse from(MatchPrediction p) {
        return new MatchPredictionResponse(
                p.getId(),
                p.getMatch().getId(),
                p.getUser().getId(),
                p.getUser().getAvatarName(),
                p.getPredictionType().getCode(),
                p.getPredictedOutcome(),
                p.getAnswerPlayer() != null ? p.getAnswerPlayer().getId() : null,
                p.getCreatedAt());
    }
}
