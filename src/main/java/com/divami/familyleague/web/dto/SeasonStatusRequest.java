package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.type.SeasonStatus;
import jakarta.validation.constraints.NotNull;

public record SeasonStatusRequest(@NotNull SeasonStatus status) {
}
