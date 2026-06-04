package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.LeaguePrediction;
import com.divami.familyleague.domain.LeaguePredictionPosition;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record LeaguePredictionResponse(
        UUID seasonId,
        UUID userId,
        String avatarName,
        List<UUID> rankedSeasonTeamIds,
        OffsetDateTime createdAt) {

    /** {@code positions} must already be ordered by position ascending. */
    public static LeaguePredictionResponse of(LeaguePrediction header, List<LeaguePredictionPosition> positions) {
        return new LeaguePredictionResponse(
                header.getSeason().getId(),
                header.getUser().getId(),
                header.getUser().getAvatarName(),
                positions.stream().map(p -> p.getSeasonTeam().getId()).toList(),
                header.getCreatedAt());
    }
}
