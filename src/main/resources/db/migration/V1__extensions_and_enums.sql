-- V1: Extensions and enum types (foundation for all later migrations)

-- citext: case-insensitive text for email, avatar_name, brand/team names (R3)
CREATE EXTENSION IF NOT EXISTS citext;
-- btree_gist: lets the roster-overlap exclusion constraint mix = and && (R4)
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Native PG enums: compact (4-byte oid, not the literal string per row), type-safe (R6).
-- Adding a value later is `ALTER TYPE ... ADD VALUE` in a new migration.
CREATE TYPE role_name        AS ENUM ('ADMIN', 'USER');
CREATE TYPE oauth_provider   AS ENUM ('GOOGLE');
CREATE TYPE season_status    AS ENUM ('DRAFT', 'OPEN', 'LOCKED', 'CLOSED');
CREATE TYPE match_stage      AS ENUM ('LEAGUE', 'PLAYOFF', 'FINAL');
CREATE TYPE match_status     AS ENUM ('SCHEDULED', 'POSTPONED', 'PLAYED', 'ABANDONED');
CREATE TYPE answer_kind      AS ENUM ('TEAM_SLOT', 'PLAYER');
CREATE TYPE predicted_outcome AS ENUM ('HOME', 'AWAY', 'DRAW');
CREATE TYPE email_event_type AS ENUM ('PREDICTION_REMINDER', 'RESULT_ALERT', 'LEADERBOARD_READY', 'BULK');
CREATE TYPE email_status     AS ENUM ('PENDING', 'SENT', 'FAILED');
