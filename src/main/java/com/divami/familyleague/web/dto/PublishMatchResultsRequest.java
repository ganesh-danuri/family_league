package com.divami.familyleague.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Admin payload: one or more published outcomes for a match (one per prediction type). */
public record PublishMatchResultsRequest(
        @NotEmpty @Valid List<MatchResultItem> results) {
}
