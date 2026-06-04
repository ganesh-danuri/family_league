package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.SeasonTeam;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SeasonTeamResponse(
        UUID id,
        UUID seasonId,
        UUID teamId,
        String teamCanonicalName,
        String displayName,
        OffsetDateTime createdAt) {

    public static SeasonTeamResponse from(SeasonTeam st) {
        return new SeasonTeamResponse(
                st.getId(),
                st.getSeason().getId(),
                st.getTeam().getId(),
                st.getTeam().getCanonicalName(),
                st.getDisplayName(),
                st.getCreatedAt());
    }
}
