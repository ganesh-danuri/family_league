package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.type.PredictedOutcome;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

/**
 * One published outcome. Exactly one of {@code outcome} / {@code playerId} must be set, aligned with
 * the prediction type's answer kind. No points field — scoring is system-only (vision 125).
 */
public record MatchResultItem(
        @NotBlank String predictionTypeCode,
        PredictedOutcome outcome,
        UUID playerId) {
}
