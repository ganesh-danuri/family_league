package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.type.SeasonStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SeasonResponse(
        UUID id,
        UUID leagueId,
        String name,
        SeasonStatus status,
        OffsetDateTime leaguePredictionLockAt,
        OffsetDateTime createdAt) {

    public static SeasonResponse from(Season season) {
        return new SeasonResponse(
                season.getId(),
                season.getLeague().getId(),
                season.getName(),
                season.getStatus(),
                season.getLeaguePredictionLockAt(),
                season.getCreatedAt());
    }
}
