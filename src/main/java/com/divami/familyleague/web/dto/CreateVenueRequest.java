package com.divami.familyleague.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateVenueRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(min = 2, max = 2) String country,
        @NotBlank @Size(max = 64) String timezone,
        @Positive Integer capacity) {
}
