package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.SeasonStanding;
import java.util.UUID;

public record SeasonStandingResponse(
        Short position,
        UUID seasonTeamId,
        String displayName) {

    public static SeasonStandingResponse from(SeasonStanding s) {
        return new SeasonStandingResponse(
                s.getPosition(),
                s.getSeasonTeam().getId(),
                s.getSeasonTeam().getDisplayName());
    }
}
