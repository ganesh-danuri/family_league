-- V3: League structure (D1, D3, D4, D5, D15). Audit columns inlined per table (D10).

CREATE TABLE league (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name        citext NOT NULL,
    description text,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
CREATE UNIQUE INDEX ux_league_name ON league (name) WHERE deleted = false;

CREATE TABLE season (
    id                         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    league_id                  uuid NOT NULL REFERENCES league (id),
    name                       varchar(50) NOT NULL,
    status                     season_status NOT NULL DEFAULT 'DRAFT',
    league_prediction_lock_at  timestamptz,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
CREATE UNIQUE INDEX ux_season_league_name ON season (league_id, name) WHERE deleted = false;
CREATE INDEX ix_season_league_id ON season (league_id);

CREATE TABLE team (
    id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    canonical_name citext NOT NULL,
    external_ref   varchar(64),
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
CREATE UNIQUE INDEX ux_team_canonical_name ON team (canonical_name) WHERE deleted = false;

CREATE TABLE season_team (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    season_id    uuid NOT NULL REFERENCES season (id),
    team_id      uuid NOT NULL REFERENCES team (id),
    display_name varchar(100) NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
CREATE UNIQUE INDEX ux_season_team ON season_team (season_id, team_id) WHERE deleted = false;
CREATE INDEX ix_season_team_team_id ON season_team (team_id);

CREATE TABLE player (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name         varchar(100) NOT NULL,
    external_ref varchar(64),
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);

CREATE TABLE player_team_membership (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id   uuid NOT NULL REFERENCES player (id),
    team_id     uuid NOT NULL REFERENCES team (id),
    season_id   uuid NOT NULL REFERENCES season (id),
    valid_from  timestamptz NOT NULL,
    valid_to    timestamptz,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid,
    CONSTRAINT ck_membership_validity CHECK (valid_to IS NULL OR valid_to > valid_from),
    -- No overlapping membership for the same player within a season (R4); ignores soft-deleted rows
    CONSTRAINT ex_membership_no_overlap EXCLUDE USING gist (
        player_id WITH =, season_id WITH =, tstzrange(valid_from, valid_to) WITH &&
    ) WHERE (deleted = false)
);
CREATE INDEX ix_membership_player ON player_team_membership (player_id);
CREATE INDEX ix_membership_team   ON player_team_membership (team_id);
CREATE INDEX ix_membership_season ON player_team_membership (season_id);

CREATE TABLE venue (
    id        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name      varchar(150) NOT NULL,
    city      varchar(100) NOT NULL,
    country   char(2) NOT NULL,
    timezone  varchar(64) NOT NULL,
    capacity  int,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);

CREATE TABLE season_team_home_venue (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season_team_id uuid   NOT NULL REFERENCES season_team (id),
    venue_id       bigint NOT NULL REFERENCES venue (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
CREATE UNIQUE INDEX ux_home_venue ON season_team_home_venue (season_team_id, venue_id) WHERE deleted = false;
CREATE INDEX ix_home_venue_venue ON season_team_home_venue (venue_id);
