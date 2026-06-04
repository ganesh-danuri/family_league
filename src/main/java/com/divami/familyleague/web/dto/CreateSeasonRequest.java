package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSeasonRequest(
        @NotBlank @Size(max = 50) String name) {
}
