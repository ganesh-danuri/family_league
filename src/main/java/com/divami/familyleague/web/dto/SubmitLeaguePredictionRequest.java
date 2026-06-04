package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

/** The full leaderboard ranking: season-team ids in finishing order (index 0 = 1st place). */
public record SubmitLeaguePredictionRequest(
        @NotEmpty List<UUID> rankedSeasonTeamIds) {
}
