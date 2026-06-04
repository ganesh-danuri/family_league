-- V5: League predictions, actual standings, leaderboard, and notifications.

CREATE TABLE league_prediction (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    season_id   uuid NOT NULL REFERENCES season (id),
    user_id     uuid NOT NULL REFERENCES app_user (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
CREATE UNIQUE INDEX ux_league_prediction ON league_prediction (season_id, user_id) WHERE deleted = false;

-- One row per predicted slot (~12M/season). Slim audit (created_* + deleted).
CREATE TABLE league_prediction_position (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    league_prediction_id uuid NOT NULL REFERENCES league_prediction (id),
    position             smallint NOT NULL,
    season_team_id       uuid NOT NULL REFERENCES season_team (id),
    is_correct           boolean,
    points_awarded       smallint NOT NULL DEFAULT 0,
    created_at           timestamptz NOT NULL DEFAULT now(),
    created_by           uuid,
    deleted              boolean NOT NULL DEFAULT false,
    CONSTRAINT ck_position_positive CHECK (position >= 1)
);
CREATE UNIQUE INDEX ux_lpp_position ON league_prediction_position (league_prediction_id, position) WHERE deleted = false;
CREATE UNIQUE INDEX ux_lpp_team     ON league_prediction_position (league_prediction_id, season_team_id) WHERE deleted = false;

-- Actual final standings (admin-published) — what league predictions are scored against (D8).
CREATE TABLE season_standing (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season_id      uuid NOT NULL REFERENCES season (id),
    position       smallint NOT NULL,
    season_team_id uuid NOT NULL REFERENCES season_team (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid,
    CONSTRAINT ck_standing_positive CHECK (position >= 1)
);
CREATE UNIQUE INDEX ux_standing_position ON season_standing (season_id, position) WHERE deleted = false;
CREATE UNIQUE INDEX ux_standing_team     ON season_standing (season_id, season_team_id) WHERE deleted = false;

-- Recalculated per season (1M rows). total_points = SUM(points_awarded); rank computed at read (D12).
CREATE TABLE leaderboard_entry (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season_id      uuid NOT NULL REFERENCES season (id),
    user_id        uuid NOT NULL REFERENCES app_user (id),
    total_points   int NOT NULL DEFAULT 0,
    last_recalc_at timestamptz,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
CREATE UNIQUE INDEX ux_leaderboard_entry ON leaderboard_entry (season_id, user_id) WHERE deleted = false;
CREATE INDEX ix_leaderboard_rank ON leaderboard_entry (season_id, total_points DESC);

CREATE TABLE email_template (
    id               int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code             varchar(50) NOT NULL UNIQUE,
    subject_template varchar(200) NOT NULL,
    body_template    text NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);

-- ~80M rows/season. Partitioning deferred. Body rendered from template + params at send (D16).
CREATE TABLE email_log (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    to_user_id   uuid NOT NULL REFERENCES app_user (id),
    event_type   email_event_type NOT NULL,
    template_id  int  NOT NULL REFERENCES email_template (id),
    params       jsonb,
    status       email_status NOT NULL DEFAULT 'PENDING',
    scheduled_at timestamptz NOT NULL,
    sent_at      timestamptz,
    created_at   timestamptz NOT NULL DEFAULT now(),
    created_by   uuid,
    deleted      boolean NOT NULL DEFAULT false
);
CREATE INDEX ix_email_log_due     ON email_log (status, scheduled_at);  -- scheduler picks due PENDING
CREATE INDEX ix_email_log_user    ON email_log (to_user_id);
CREATE INDEX brin_email_log_sched ON email_log USING brin (scheduled_at);  -- tiny on time-ordered data (R7)

-- DB-level league-prediction lock (vision 124): block new/changed slots after the season lock,
-- still allow the scoring UPDATE. Header insert is also guarded.
CREATE FUNCTION enforce_league_prediction_lock() RETURNS trigger AS $$
DECLARE lock_at timestamptz;
BEGIN
    SELECT s.league_prediction_lock_at INTO lock_at FROM season s WHERE s.id = NEW.season_id;
    IF lock_at IS NOT NULL AND now() >= lock_at THEN
        RAISE EXCEPTION 'League prediction window closed for season % (locked at %)', NEW.season_id, lock_at
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_league_prediction_lock
    BEFORE INSERT ON league_prediction
    FOR EACH ROW EXECUTE FUNCTION enforce_league_prediction_lock();

CREATE FUNCTION enforce_league_position_lock() RETURNS trigger AS $$
DECLARE lock_at timestamptz;
BEGIN
    SELECT s.league_prediction_lock_at INTO lock_at
    FROM league_prediction lp JOIN season s ON s.id = lp.season_id
    WHERE lp.id = NEW.league_prediction_id;
    IF lock_at IS NOT NULL AND now() >= lock_at THEN
        IF TG_OP = 'INSERT'
           OR NEW.position IS DISTINCT FROM OLD.position
           OR NEW.season_team_id IS DISTINCT FROM OLD.season_team_id THEN
            RAISE EXCEPTION 'League prediction locked (locked at %); slots cannot change', lock_at
                USING ERRCODE = 'check_violation';
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_league_position_lock
    BEFORE INSERT OR UPDATE ON league_prediction_position
    FOR EACH ROW EXECUTE FUNCTION enforce_league_position_lock();
