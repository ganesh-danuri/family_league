-- V4: Matches, prediction-type catalog, predictions, results, and the DB-level lock (vision 124).

CREATE TABLE match (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season_id            uuid   NOT NULL REFERENCES season (id),
    home_season_team_id  uuid   NOT NULL REFERENCES season_team (id),
    away_season_team_id  uuid   NOT NULL REFERENCES season_team (id),
    start_time           timestamptz NOT NULL,
    venue_id             bigint NOT NULL REFERENCES venue (id),
    stage                match_stage  NOT NULL,
    status               match_status NOT NULL DEFAULT 'SCHEDULED',
    prediction_lock_at   timestamptz  NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid,
    CONSTRAINT ck_match_distinct_teams CHECK (home_season_team_id <> away_season_team_id)
);
CREATE INDEX ix_match_season_start ON match (season_id, start_time);
CREATE INDEX ix_match_lock_at      ON match (prediction_lock_at);

CREATE TABLE prediction_type (
    id          int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        varchar(30) NOT NULL UNIQUE,
    answer_kind answer_kind NOT NULL,
    points      smallint NOT NULL DEFAULT 1,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid
);
INSERT INTO prediction_type (code, answer_kind) VALUES
    ('WINNER', 'TEAM_SLOT'), ('TOSS', 'TEAM_SLOT'), ('PLAYER_OF_MATCH', 'PLAYER');

-- The giant (~222M rows/season). Partitioning deferred. Slim audit (R2: created_* + deleted only).
CREATE TABLE match_prediction (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season_id          uuid   NOT NULL REFERENCES season (id),          -- denormalized partition key (D13)
    match_id           bigint NOT NULL REFERENCES match (id),
    user_id            uuid   NOT NULL REFERENCES app_user (id),
    prediction_type_id int    NOT NULL REFERENCES prediction_type (id),
    predicted_outcome  predicted_outcome,                              -- WINNER/TOSS slot (R1)
    answer_player_id   uuid   REFERENCES player (id),                  -- PLAYER_OF_MATCH (R1)
    is_correct         boolean,                                        -- null until publish
    points_awarded     smallint NOT NULL DEFAULT 0,
    created_at         timestamptz NOT NULL DEFAULT now(),
    created_by         uuid,
    deleted            boolean NOT NULL DEFAULT false,
    -- Exclusive arc: exactly one answer column set (kind-alignment + DRAW-only-for-WINNER are app-layer)
    CONSTRAINT ck_prediction_answer_arc CHECK (
        (predicted_outcome IS NOT NULL AND answer_player_id IS NULL)
     OR (predicted_outcome IS NULL     AND answer_player_id IS NOT NULL)
    )
) WITH (fillfactor = 90);  -- room for the in-place HOT scoring UPDATE at publish (R5)
CREATE UNIQUE INDEX ux_match_prediction ON match_prediction (match_id, user_id, prediction_type_id) WHERE deleted = false;
CREATE INDEX ix_match_prediction_user_season ON match_prediction (user_id, season_id);
CREATE INDEX ix_match_prediction_scoring ON match_prediction (match_id, prediction_type_id)
    INCLUDE (predicted_outcome, answer_player_id, points_awarded);  -- covering, for set-based recalc (R7)

CREATE TABLE match_result (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id           bigint NOT NULL REFERENCES match (id),
    prediction_type_id int    NOT NULL REFERENCES prediction_type (id),
    correct_outcome    predicted_outcome,
    correct_player_id  uuid   REFERENCES player (id),
    published_at       timestamptz NOT NULL DEFAULT now(),
    published_by       uuid   NOT NULL REFERENCES app_user (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid, updated_at timestamptz, updated_by uuid,
    deleted     boolean NOT NULL DEFAULT false, deleted_at timestamptz, deleted_by uuid,
    CONSTRAINT ck_result_answer_arc CHECK (
        (correct_outcome IS NOT NULL AND correct_player_id IS NULL)
     OR (correct_outcome IS NULL     AND correct_player_id IS NOT NULL)
    )
);
CREATE UNIQUE INDEX ux_match_result ON match_result (match_id, prediction_type_id) WHERE deleted = false;

-- DB-level prediction lock (vision 124): the guarantee behind the app-layer check.
-- Blocks new predictions and answer changes after lock; still allows the system's scoring UPDATE.
CREATE FUNCTION enforce_match_prediction_lock() RETURNS trigger AS $$
DECLARE lock_at timestamptz;
BEGIN
    SELECT prediction_lock_at INTO lock_at FROM match WHERE id = NEW.match_id;
    IF TG_OP = 'INSERT' AND now() >= lock_at THEN
        RAISE EXCEPTION 'Match % prediction window closed (locked at %)', NEW.match_id, lock_at
            USING ERRCODE = 'check_violation';
    ELSIF TG_OP = 'UPDATE' AND now() >= lock_at
          AND (NEW.predicted_outcome IS DISTINCT FROM OLD.predicted_outcome
            OR NEW.answer_player_id  IS DISTINCT FROM OLD.answer_player_id) THEN
        RAISE EXCEPTION 'Match % prediction locked (locked at %); answer cannot change', NEW.match_id, lock_at
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_match_prediction_lock
    BEFORE INSERT OR UPDATE ON match_prediction
    FOR EACH ROW EXECUTE FUNCTION enforce_match_prediction_lock();
