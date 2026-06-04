package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.type.MatchStage;
import com.divami.familyleague.domain.type.MatchStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MatchResponse(
        Long id,
        UUID seasonId,
        UUID homeSeasonTeamId,
        String homeDisplayName,
        UUID awaySeasonTeamId,
        String awayDisplayName,
        Long venueId,
        String venueName,
        OffsetDateTime startTime,
        OffsetDateTime predictionLockAt,
        MatchStage stage,
        MatchStatus status,
        OffsetDateTime createdAt) {

    public static MatchResponse from(Match m) {
        return new MatchResponse(
                m.getId(),
                m.getSeason().getId(),
                m.getHomeSeasonTeam().getId(),
                m.getHomeSeasonTeam().getDisplayName(),
                m.getAwaySeasonTeam().getId(),
                m.getAwaySeasonTeam().getDisplayName(),
                m.getVenue().getId(),
                m.getVenue().getName(),
                m.getStartTime(),
                m.getPredictionLockAt(),
                m.getStage(),
                m.getStatus(),
                m.getCreatedAt());
    }
}
