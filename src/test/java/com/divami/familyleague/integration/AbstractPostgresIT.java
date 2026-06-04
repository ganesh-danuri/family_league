package com.divami.familyleague.integration;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base for integration tests that run against a real PostgreSQL (Testcontainers). Flyway applies
 * the full schema — including the native enums, citext, constraints and lock triggers — so these
 * tests exercise behavior H2 cannot emulate. Requires a running Docker daemon.
 *
 * <p>Singleton-container pattern: the container is started once in a static initializer and never
 * stopped (Ryuk reaps it at JVM exit), so the port stays stable while Spring reuses the cached
 * context across IT classes. {@code @ServiceConnection} wires Boot's datasource to it.
 */
@SpringBootTest
@Transactional // each test runs in its own transaction and rolls back, isolating seed data
@TestPropertySource(properties = {
        // Bootstrap admin is skipped in tests; the JWT secret just needs to satisfy HS256 (>=32 bytes).
        "bootstrap.admin.email=",
        "jwt.secret=test-secret-that-is-at-least-32-bytes-long-xx"
})
abstract class AbstractPostgresIT {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected JdbcTemplate jdbc;

    /** Ids of a freshly-seeded scenario: two users, a season, a match, and a WINNER prediction type. */
    protected record Seed(UUID user1, UUID user2, UUID seasonId, long matchId,
                          int winnerTypeId, UUID homeSeasonTeamId, UUID awaySeasonTeamId) {
    }

    /**
     * Seeds one league/season/match with two season-teams, two users, and a WINNER prediction type.
     * The match (and the season's league lock) lock at {@code lockAt}; start_time is one hour later.
     */
    protected Seed seed(OffsetDateTime lockAt) {
        UUID user1 = insertUser("u1+" + UUID.randomUUID() + "@ex.com", "User" + shortId());
        UUID user2 = insertUser("u2+" + UUID.randomUUID() + "@ex.com", "User" + shortId());

        UUID leagueId = UUID.randomUUID();
        jdbc.update("INSERT INTO league (id, name) VALUES (?, ?)", leagueId, "League-" + leagueId);

        UUID seasonId = UUID.randomUUID();
        jdbc.update("INSERT INTO season (id, league_id, name, status, league_prediction_lock_at) "
                + "VALUES (?, ?, ?, ?::season_status, ?)", seasonId, leagueId, "2026", "OPEN", lockAt);

        UUID homeSt = insertSeasonTeam(seasonId, "Home");
        UUID awaySt = insertSeasonTeam(seasonId, "Away");

        Long venueId = jdbc.queryForObject(
                "INSERT INTO venue (name, city, country, timezone) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class, "Stadium", "City", "IN", "Asia/Kolkata");

        Long matchId = jdbc.queryForObject(
                "INSERT INTO match (season_id, home_season_team_id, away_season_team_id, start_time, "
                + "venue_id, stage, prediction_lock_at) VALUES (?, ?, ?, ?, ?, ?::match_stage, ?) RETURNING id",
                Long.class, seasonId, homeSt, awaySt, lockAt.plusHours(1), venueId, "LEAGUE", lockAt);

        // WINNER (TEAM_SLOT, 1 point) is part of the catalog seeded by migration V4 — look it up.
        Integer winnerTypeId = jdbc.queryForObject(
                "SELECT id FROM prediction_type WHERE code = 'WINNER' AND deleted = false", Integer.class);

        return new Seed(user1, user2, seasonId, matchId, winnerTypeId, homeSt, awaySt);
    }

    protected UUID insertUser(String email, String avatar) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO app_user (id, email, avatar_name) VALUES (?, ?, ?)", id, email, avatar);
        return id;
    }

    private UUID insertSeasonTeam(UUID seasonId, String displayName) {
        UUID teamId = UUID.randomUUID();
        jdbc.update("INSERT INTO team (id, canonical_name) VALUES (?, ?)", teamId, "Team-" + teamId);
        UUID seasonTeamId = UUID.randomUUID();
        jdbc.update("INSERT INTO season_team (id, season_id, team_id, display_name) VALUES (?, ?, ?, ?)",
                seasonTeamId, seasonId, teamId, displayName);
        return seasonTeamId;
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
