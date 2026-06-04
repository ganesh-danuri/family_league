# Family League — Database Schema (Final)

The authoritative data model for the platform described in [vision.md](vision.md).
Self-contained: entities, final column types, constraints, scale/physical design, and the
decision log (with justifications) the vision requires.

> **North Star — Admin builds the structure. Users predict. System scores.**
> Every entity is scaffolding for those three verbs.

Target scale: **1M users now, headroom to 5M.** One table dominates the design —
`MatchPrediction` (~222M rows/season @ 1M users). All choices serve it.

---

## 1. Conventions

- **PKs:** hot tables (`MatchPrediction`, `LeaguePredictionPosition`, `EmailLog`,
  `LeaderboardEntry`) use **`bigint` identity** — `int4` overflows at 2.1B (hit in ~2
  seasons @ 5M). Structural tables may use UUID.
- **Soft delete everywhere:** no hard deletes. Audit columns:
  `created_at`, `created_by`, `updated_at`, `updated_by`, `deleted`, `deleted_at`,
  `deleted_by`, auto-populated via JPA auditing. **Exception — `MatchPrediction` carries
  only `created_at`/`created_by`** (immutable after lock; saves ~7 GB/season).
- **Enums:** stored as **smallint-backed** codes (stable code↔value map) or native Postgres
  `ENUM` (4B). Never `@Enumerated(STRING)` (stores the literal per row) or `ORDINAL`
  (reorder-fragile).
- **Timestamps:** `timestamptz`, stored UTC. Display tz comes from `Venue.timezone`.
- **Text uniqueness:** `citext` (or unique index on `lower(col)`) for `email`,
  `avatar_name`, and brand/team names — these are case-insensitive.
- **FK on-delete:** `RESTRICT` / `NO ACTION` everywhere (soft delete only; never cascade).
- **Indexes & unique constraints on hot tables are partial** (`WHERE deleted = false`).

---

## 2. ER overview

```
            ┌─────────┐
            │  User   │──< UserRole >── Role
            └────┬────┘
       makes     │
   ┌─────────────┼──────────────────────┐
MatchPrediction  LeaguePrediction     EmailLog ── EmailTemplate
   │             │
   │             └──< LeaguePredictionPosition >── SeasonTeam
   │ scored vs
MatchResult

League ──< Season ──< SeasonTeam >── Team
              │           │   └──< SeasonTeamHomeVenue >── Venue
              │           └──< PlayerTeamMembership >── Player
              ├──< Match >── (home/away SeasonTeam, venue)
              └──< SeasonStanding >── SeasonTeam   (actual final result)

PredictionType   (catalog: WINNER / TOSS / PLAYER_OF_MATCH)
```

---

## 3. Identity & access

### User
| Column | Type | N? | Notes |
|---|---|---|---|
| id | UUID | no | external-facing |
| email | citext varchar(254) | no | unique; RFC max 254 |
| password_hash | varchar(100) | yes | null if OAuth-only |
| oauth_provider | enum | yes | GOOGLE/… |
| avatar_name | citext varchar(50) | no | unique (anti-impersonation) |
| profile_pic_url | varchar(512) | yes | object-store key/URL |

### Role · UserRole
- `Role(id smallint, name enum ADMIN/USER)`.
- `UserRole(user_id, role_id)` — composite PK, no surrogate; indexed both directions. RBAC
  derives from these rows (Spring Security).

---

## 4. League structure

### League
`id` · `name citext varchar(100) UNIQUE` · `description text?`. The umbrella brand (D1).

### Season
| Column | Type | N? | Notes |
|---|---|---|---|
| league_id | FK | no | indexed |
| name | varchar(50) | no | "2026" |
| status | enum smallint | no | DRAFT→OPEN→LOCKED→CLOSED |
| league_prediction_lock_at | timestamptz | yes | = first match start − 4h (D10) |

`(league_id, name)` unique. Cannot reach `OPEN` until the full schedule is loaded (D10).
Status transitions guarded in app (state machine) + audited.

### Team
`id` · `canonical_name citext varchar(100) UNIQUE` · `external_ref varchar(64)?` (idempotent
imports). Stable franchise identity; never matched on for results (D4).

### SeasonTeam (D3, D4)
`id` · `season_id FK` · `team_id FK` · `display_name varchar(100)`.
`(season_id, team_id)` unique. The entity matches/predictions reference — **not** `Team`.

### Player
`id` · `name varchar(100)` · `external_ref varchar(64)?` (names collide; ref is the stable
import key, R8).

### PlayerTeamMembership (D5) — time-bound roster
`id` · `player_id FK` · `team_id FK` · `season_id FK` · `valid_from timestamptz` ·
`valid_to timestamptz?` (null = current).
- `CHECK (valid_to IS NULL OR valid_to > valid_from)`
- **Exclusion constraint:** no overlapping membership per player+season —
  `EXCLUDE USING gist (player_id WITH =, season_id WITH =, tstzrange(valid_from, valid_to) WITH &&)`.
- Transfers close the old row and open a new one (never overwrite).

### Venue (D15)
`id` · `name varchar(150)` · `city varchar(100)` · `country char(2)` (ISO-3166) ·
`timezone varchar(64)` (IANA) · `capacity int?`.

### SeasonTeamHomeVenue (D15) — many-to-many
`(season_team_id, venue_id)` unique. A team may have several home grounds in a season.
**Informational only — no scoring impact.**

---

## 5. Matches

### Match
| Column | Type | N? | Notes |
|---|---|---|---|
| id | bigint | no | |
| season_id | FK | no | partition key for predictions |
| home_season_team_id | FK | no | |
| away_season_team_id | FK | no | `CHECK home <> away` |
| start_time | timestamptz | no | UTC |
| venue_id | FK | no | |
| stage | enum smallint | no | LEAGUE/PLAYOFF/FINAL (D6) |
| status | enum smallint | no | SCHEDULED/POSTPONED/PLAYED/ABANDONED |
| prediction_lock_at | timestamptz | no | = start_time − 1h; indexed (lock/reminder job) |

Post season-start, only `start_time` and `venue_id` are editable; a passed lock never
reopens (D10).

### PredictionType (D7) — add-only catalog
`id` · `code enum/varchar(30) UNIQUE` (WINNER/TOSS/PLAYER_OF_MATCH) ·
`answer_kind enum` (TEAM_SLOT / PLAYER) · `points smallint default 1`.
New prediction type = new row, no code change (Open/Closed).

---

## 6. Predictions

### MatchPrediction — the giant (~222M rows/season). Partition target: `season_id` (D13; deferred in v1).
| Column | Type | N? | Notes |
|---|---|---|---|
| id | bigint identity | no | |
| season_id | bigint | no | denormalized partition key |
| match_id | FK | no | |
| user_id | FK | no | |
| prediction_type_id | int4 | no | |
| predicted_outcome | smallint | yes | HOME/AWAY/DRAW — WINNER & TOSS (R1) |
| answer_player_id | FK | yes | PLAYER_OF_MATCH only (R1) |
| is_correct | bool | yes | null until publish (unknown/right/wrong) |
| points_awarded | smallint | no, def 0 | set at publish (D12) |

- **Answer model (R1):** winner/toss reference the match's **team slot** via
  `predicted_outcome` — so you can't predict a team that isn't playing, and we drop a bigint
  FK. PotM uses `answer_player_id`.
- **Exclusive-arc CHECK:** `TEAM_SLOT` → `predicted_outcome` set & `answer_player_id` null;
  `PLAYER` → vice versa; `DRAW` legal only when type = WINNER.
- App-layer: a PotM player must belong to one of the two teams **at match time** (D5).
- **Partial unique** `(match_id, user_id, prediction_type_id) WHERE deleted=false`.
- **`fillfactor=90`** → the publish-time scoring UPDATE stays HOT (no page splits) (R5).
- Audit: `created_at`/`created_by` only (R2).

### MatchResult — published by admin (tiny: ~222 rows/season)
`id` · `match_id FK` · `prediction_type_id FK` · `correct_outcome smallint?` ·
`correct_player_id FK?` (same exclusive arc) · `published_at timestamptz` ·
`published_by FK`. `(match_id, prediction_type_id)` unique.
**On publish (D12):** one set-based `UPDATE` over the match's partition fills
`is_correct`/`points_awarded` on every prediction; leaderboard then recomputes as a `SUM`.

### LeaguePrediction (D8)
`id` · `season_id FK` · `user_id FK`. `(season_id, user_id)` unique — one per user/season.

### LeaguePredictionPosition (D8) — one row per predicted slot (~12M/season)
`id` · `league_prediction_id FK` · `position smallint` · `season_team_id FK` ·
`is_correct bool?` · `points_awarded smallint`.
- `CHECK (position >= 1)`
- partial unique `(league_prediction_id, position)` and `(league_prediction_id, season_team_id)`.
- Scored per-position (exact match) against `SeasonStanding`, same set-based path (D12).

### SeasonStanding — actual final standings (admin-published)
`id` · `season_id FK` · `position smallint` · `season_team_id FK`.
`(season_id, position)` and `(season_id, season_team_id)` unique. Already reflects the real
league's tiebreaks (e.g. NRR) — we store the order, we don't recompute it (D8).

---

## 7. Scoring output

### LeaderboardEntry — recalculated per season (1M rows/season)
`id` · `season_id FK` · `user_id FK` · `total_points int4` (= `SUM(points_awarded)`) ·
`last_recalc_at timestamptz?`. `(season_id, user_id)` unique.
- **Points never accepted via API** — written only by the server-side engine (vision 125).
- **Rank not stored** — computed at read via `RANK() OVER (ORDER BY total_points DESC)` or a
  per-season materialized view refreshed by the async job and cached (D12).

---

## 8. Notifications

### EmailLog (~80M rows/season). Partition target: month on `scheduled_at` (D13; deferred in v1).
`id bigint` · `to_user_id FK` · `event_type enum` (PREDICTION_REMINDER / RESULT_ALERT /
LEADERBOARD_READY / BULK) · `template_id FK` · `params jsonb` · `status enum smallint`
(PENDING/SENT/FAILED) · `scheduled_at timestamptz` · `sent_at timestamptz?`.
- Body is **not stored** — rendered from `template_id` + `params` at send (D16).
- Bulk admin messaging (vision 102) writes one row per recipient.
- Covers vision's "when, to whom, for what, timestamp, status" (vision 31).

### EmailTemplate
`id` · `code varchar(50) UNIQUE` · `subject_template varchar(200)` · `body_template text`.

---

## 9. Scale & physical design

> **v1 build status.** This section is the *target* physical design for 1M–5M users. v1 ships
> the full logical schema (all tables, constraints, lock triggers, partial indexes, covering
> indexes, `fillfactor=90`) as **single, non-partitioned tables**. Partitioning and partition-detach
> archival are **deferred** — they are a physical reorganization that does not change the logical
> model or any query, so they can land later without app changes. Items below are marked
> *(deferred)* where v1 does not yet implement them.

- **Partitioning** *(deferred — single tables in v1)*: `MatchPrediction` LIST/HASH by `season_id`;
  `EmailLog` RANGE by month.
- **Archival (R9, deferred — follows partitioning):** a closed season is immutable (D10) → `DETACH PARTITION` →
  compress/cold-store. The hot set is active seasons only; without this the DB grows
  unbounded (~50–65 GB/season @ 1M, ~250–325 GB @ 5M).
- **Indexing (partial `WHERE deleted=false`):**
  - MatchPrediction: PK; unique `(match_id,user_id,prediction_type_id)`;
    `(user_id,season_id)`; `(match_id,prediction_type_id) INCLUDE (predicted_outcome,
    answer_player_id, points_awarded)` (covering — no heap lookup during recalc).
  - EmailLog: `(status, scheduled_at)` (scheduler) + **BRIN on `scheduled_at`** (R7).
  - Match: `(season_id, start_time)`, `(prediction_lock_at)`.
  - LeaderboardEntry: `(season_id, total_points DESC)`.
  - All FKs explicitly indexed (Postgres does not auto-index FKs).
- **`fillfactor=90`** on MatchPrediction; tune per-partition autovacuum scale factors.
- **Read replicas** serve leaderboard + head-to-head reads; writes to primary.
- **DB-level lock trigger** (vision 124): `BEFORE INSERT/UPDATE` on predictions comparing
  `now()` to the lock column — the guarantee behind the app-layer check.

---

## 10. Decision log (with justifications)

Required by the vision ("decision log with justifications"). Each entry: what & why.

| # | Decision | Justification |
|---|---|---|
| D1 | League (umbrella) ≠ Season (instance); everything hangs off Season | Team count/roster/schedule vary per season; IPL history confirms |
| D2 | Two-team model; cricket only for now (no `sport` field) | The design stays generic via the prediction-type catalog, but multi-sport is deferred — no `sport` column until there's a need |
| D3 | `SeasonTeam` join — teams participate per-season | Team↔season is many-to-many over time (suspensions, one-off teams) |
| D4 | Team display name varies per season | Franchise renames (Daredevils→Capitals); identity is the franchise, name a per-season label |
| D5 | Time-bound roster (`PlayerTeamMembership`) | Mid-season transfers; PotM must resolve to who the player played for *then* |
| D6 | Match `stage` enum (LEAGUE/PLAYOFF/FINAL) | Playoffs are structurally identical — an enum, not a new entity |
| D7 | Add-only prediction-type catalog (Open/Closed) | New type = new row; one generic scoring rule for all types |
| D8 | Score = count of exact-match correct predictions; leaderboard scored per-position | One uniform rule; "exact position only" |
| D9 | Draw/tie is a first-class outcome | Cricket ties, football draws — a two-team result isn't always one of two teams |
| D10 | Soft delete app-wide; schedule + locks frozen at season start; locks never reopen | Lock math needs known first-match time; protects existing predictions; preserves audit |
| D11 | bigint identity PKs on hot tables | int4 overflows at 2.1B; sequential keys preserve B-tree locality |
| D12 | Denormalized, set-based scoring (`is_correct`/`points_awarded`); rank computed | Recomputing correctness by join is O(222M); turns recalc into a `SUM` |
| D13 | Partition by natural archival boundary (season / month) | A closed season is the archival unit; partition pruning matches every access pattern |
| D14 | Audit trail via JPA column auditing (`created_*`/`updated_*`, auto-populated). Hibernate Envers history tables on structural tables only is the planned upgrade — **not shipped in v1** | Per-row column auditing covers who/when with zero extra tables; a full `_AUD` row per change would double writes on the 222M-row table, so Envers is reserved for low-volume structural tables when added |
| D15 | Venue entity; teams may have multiple home grounds per season | Normalization + timezone; split-home seasons are real (informational only) |
| D16 | EmailLog stores `template_id` + `params`, not rendered body | Compact across tens of millions of rows; still auditable |
| R1 | Winner/toss via `predicted_outcome` slot enum (dropped `answer_season_team_id`) | Can't predict a team not in the match; smaller hot row |
| R2 | Slim audit (created_* only) on MatchPrediction | Immutable post-lock; saves ~7 GB/season |
| R3 | `citext` for email/avatar_name/brand names | Case-insensitive uniqueness; anti-impersonation |
| R4 | Exclusion constraint for roster overlap | A plain unique can't express "no time overlap" |
| R5 | `fillfactor=90` + autovacuum tuning on MatchPrediction | Keeps publish-time scoring UPDATE HOT, no page splits |
| R6 | smallint-backed enums | `@Enumerated(STRING)` would store ~3 GB of literals on the hot table |
| R7 | BRIN on `EmailLog.scheduled_at`; covering scoring index | BRIN is KB vs GB on time-ordered data; covering index avoids heap lookups |
| R8 | `external_ref` on Player/Team | Names collide; stable key for idempotent imports |
| R9 | Mandatory closed-season archival (partition detach) | Bounds the hot set; DB otherwise grows unbounded |

---

## 11. Open questions

1. **Head-to-head visibility** (vision 33): users see others' predictions only after the
   window closes — a read-time authz rule, no new entity. Confirm enforcement point.
2. **Bulk-message audience** (vision 102): store the selection criteria, or just the
   resulting per-recipient `EmailLog` rows? (Leaning: just the rows.)
