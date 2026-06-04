package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.League;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LeagueResponse(UUID id, String name, String description, OffsetDateTime createdAt) {

    public static LeagueResponse from(League league) {
        return new LeagueResponse(league.getId(), league.getName(), league.getDescription(),
                league.getCreatedAt());
    }
}
