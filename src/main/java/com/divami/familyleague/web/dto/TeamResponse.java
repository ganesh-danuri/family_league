package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.Team;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TeamResponse(UUID id, String canonicalName, String externalRef, OffsetDateTime createdAt) {

    public static TeamResponse from(Team team) {
        return new TeamResponse(team.getId(), team.getCanonicalName(), team.getExternalRef(),
                team.getCreatedAt());
    }
}
