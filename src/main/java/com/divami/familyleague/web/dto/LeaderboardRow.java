package com.divami.familyleague.web.dto;

import java.util.UUID;

/** Projection row from the leaderboard query (rank is added at read time by the service). */
public record LeaderboardRow(UUID userId, String email, Integer totalPoints) {
}
