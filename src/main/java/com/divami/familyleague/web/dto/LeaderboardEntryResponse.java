package com.divami.familyleague.web.dto;

import java.util.UUID;

/** A ranked leaderboard line. Rank is computed at read (D12), 1-based across the full ordering. */
public record LeaderboardEntryResponse(
        long rank,
        UUID userId,
        String email,
        Integer totalPoints) {
}
