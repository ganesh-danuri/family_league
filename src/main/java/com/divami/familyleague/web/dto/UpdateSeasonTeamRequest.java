package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSeasonTeamRequest(
        @NotBlank @Size(max = 100) String displayName) {
}
