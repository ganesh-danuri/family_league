package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

/** Admin payload: the final table as an ordered list of season-team ids (position 1..N). */
public record PublishStandingsRequest(
        @NotEmpty List<UUID> rankedSeasonTeamIds) {
}
