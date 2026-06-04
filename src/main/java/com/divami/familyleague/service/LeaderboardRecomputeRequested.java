package com.divami.familyleague.service;

import java.util.UUID;

/**
 * Published (inside the publish transaction) when a result or standings change should trigger a
 * leaderboard recompute. Handled after commit, asynchronously, by {@link LeaderboardRecomputeListener}.
 */
public record LeaderboardRecomputeRequested(UUID seasonId) {
}
