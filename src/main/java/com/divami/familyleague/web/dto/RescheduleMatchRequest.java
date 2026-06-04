package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

/** Only time and venue are editable after a season is open (D10). */
public record RescheduleMatchRequest(
        @NotNull OffsetDateTime startTime,
        @NotNull Long venueId) {
}
