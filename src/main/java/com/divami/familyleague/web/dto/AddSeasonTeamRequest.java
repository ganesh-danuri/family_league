package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record AddSeasonTeamRequest(
        @NotNull UUID teamId,
        @NotBlank @Size(max = 100) String displayName) {
}
