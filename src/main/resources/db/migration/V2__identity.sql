-- V2: Identity & access (RBAC). Audit columns are inlined per table (D10);
-- created_by/updated_by/deleted_by hold the acting user's id (no FK — actor may be system).

CREATE TABLE role (
    id          smallint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        role_name NOT NULL UNIQUE,
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid,
    updated_at  timestamptz,
    updated_by  uuid,
    deleted     boolean NOT NULL DEFAULT false,
    deleted_at  timestamptz,
    deleted_by  uuid
);

CREATE TABLE app_user (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email           citext NOT NULL,
    password_hash   varchar(100),
    oauth_provider  oauth_provider,
    avatar_name     citext NOT NULL,
    profile_pic_url varchar(512),
    created_at      timestamptz NOT NULL DEFAULT now(),
    created_by      uuid,
    updated_at      timestamptz,
    updated_by      uuid,
    deleted         boolean NOT NULL DEFAULT false,
    deleted_at      timestamptz,
    deleted_by      uuid
);
-- Case-insensitive uniqueness, ignoring soft-deleted rows (R3, partial unique).
CREATE UNIQUE INDEX ux_app_user_email       ON app_user (email)       WHERE deleted = false;
CREATE UNIQUE INDEX ux_app_user_avatar_name ON app_user (avatar_name) WHERE deleted = false;

CREATE TABLE user_role (
    user_id     uuid     NOT NULL REFERENCES app_user (id),
    role_id     smallint NOT NULL REFERENCES role (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    created_by  uuid,
    updated_at  timestamptz,
    updated_by  uuid,
    deleted     boolean NOT NULL DEFAULT false,
    deleted_at  timestamptz,
    deleted_by  uuid,
    PRIMARY KEY (user_id, role_id)
);
-- FK indexes (Postgres does not auto-index FKs)
CREATE INDEX ix_user_role_role_id ON user_role (role_id);

-- Seed the two roles
INSERT INTO role (name) VALUES ('ADMIN'), ('USER');
