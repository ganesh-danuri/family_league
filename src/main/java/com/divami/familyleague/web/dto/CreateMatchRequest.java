package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.type.MatchStage;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateMatchRequest(
        @NotNull UUID homeSeasonTeamId,
        @NotNull UUID awaySeasonTeamId,
        @NotNull Long venueId,
        @NotNull OffsetDateTime startTime,
        @NotNull MatchStage stage) {
}
