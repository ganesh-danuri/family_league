package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.type.PredictedOutcome;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

/**
 * Submit/change a prediction for one type on a match. Provide {@code outcome} for TEAM_SLOT types
 * (WINNER/TOSS) or {@code playerId} for PLAYER types (PLAYER_OF_MATCH) — exactly one (R1).
 */
public record SubmitMatchPredictionRequest(
        @NotBlank String predictionTypeCode,
        PredictedOutcome outcome,
        UUID playerId) {
}
