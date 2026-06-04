# Family League

A Spring Boot REST backend where family and friends predict the outcomes of a real
sports league and earn points when their predictions match the actual results.
Admins build the league structure, users predict, and the system scores. UI is out of
scope — this is the service tier only.

## Documentation

- [Business requirements / vision](docs/vision.md)
- [Database schema + decision log](docs/schema.md)

## Tech stack

- Java 17, Spring Boot 4.x (Spring Web MVC, Spring Data JPA, Spring Security)
- PostgreSQL 12+ (schema owned by Flyway migrations `V1`–`V6`; Hibernate only validates)
- JWT (HS256) stateless auth, role-based access (`ADMIN` / `USER`)
- Scheduled email outbox + prediction reminders

## Prerequisites

- Java 17
- Maven (the Maven Wrapper is bundled, so a system Maven is optional)
- PostgreSQL 12+ running locally or reachable over the network. The `citext` and
  `btree_gist` extensions are created by the migrations (needs a DB role that can
  `CREATE EXTENSION`).

## Setup

### 1. Configure environment variables

```bash
cp .env.example .env
```

Edit `.env` for your local Postgres and secrets. Key variables:

| Variable | Purpose |
|---|---|
| `SERVER_PORT` | HTTP port (default 8080) |
| `SPRING_PROFILES_ACTIVE` | `dev` / `prod` / `test` |
| `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USERNAME` / `DB_PASSWORD` | Datasource (default DB name `family_league`) |
| `JWT_SECRET` | HS256 secret, **must be ≥ 32 bytes**; change for non-dev |
| `JWT_EXPIRATION_MINUTES` | Token lifetime (default 720) |
| `BOOTSTRAP_ADMIN_EMAIL` / `BOOTSTRAP_ADMIN_PASSWORD` / `BOOTSTRAP_ADMIN_AVATAR` | One-time admin created on first startup if no admin exists (blank = skip). This is the **only** way an admin is provisioned. |
| `MATCH_LOCK_HOURS` / `LEAGUE_LOCK_HOURS` | Prediction lock windows (default 1h / 4h before start) |

No secrets are committed: `.env` is gitignored; `.env.example` is the template.

### 2. Create the database

```bash
createdb -U postgres family_league
```

Flyway runs the migrations automatically on first startup — no manual schema setup.

## Run the app

```bash
set -a && source .env && set +a
./mvnw spring-boot:run
```

On Windows:

```cmd
mvnw.cmd spring-boot:run
```

The app starts on `http://localhost:8080` (or `SERVER_PORT`).

### Run as a packaged JAR

```bash
./mvnw clean package
set -a && source .env && set +a
java -jar target/family-league-0.0.1-SNAPSHOT.jar
```

## HTTPS

The `dev` profile runs over plain HTTP so a clean clone starts with no extra setup.
HTTPS is enabled in the `prod` profile (vision §7). Generate a self-signed keystore for
local/prod testing:

```bash
keytool -genkeypair -alias family-league -keyalg RSA -keysize 2048 \
  -storetype PKCS12 -keystore src/main/resources/keystore.p12 \
  -validity 365 -dname "CN=localhost" -storepass change-me-keystore-password
```

Set `SSL_KEYSTORE`, `SSL_KEYSTORE_PASSWORD`, `SSL_KEYSTORE_TYPE`, and `SSL_KEY_ALIAS`
in `.env` (see `.env.example`), then run with `SPRING_PROFILES_ACTIVE=prod`. The app
will serve `https://localhost:8080`. Keystores are gitignored — never commit them.

## Quick start

```bash
# Register a user
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"password123","avatarName":"Alice"}'

# Log in -> returns { "token": "...", "tokenType": "Bearer", "expiresAt": "..." }
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"password123"}'

# Use the token on protected routes
curl http://localhost:8080/api/v1/leagues \
  -H "Authorization: Bearer <TOKEN>"
```

## API documentation (OpenAPI)

Interactive Swagger UI and the raw OpenAPI spec are served once the app is running:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Both are public (no auth) so the contract is browsable before logging in.

## API overview

All routes are under `/api/v1`. Admin routes (`/api/v1/admin/**`) require the `ADMIN`
role; prediction and read routes require an authenticated user. List endpoints support
pagination/sort via standard `page`, `size`, and `sort` query params.

### Auth (public)
| Method | Path | Description |
|---|---|---|
| POST | `/auth/register` | Register a user |
| POST | `/auth/login` | Log in, returns a JWT |

### Reads (authenticated)
| Method | Path | Description |
|---|---|---|
| GET | `/leagues`, `/leagues/{id}` | List / get leagues |
| GET | `/leagues/{leagueId}/seasons`, `/seasons/{id}` | Seasons |
| GET | `/teams`, `/teams/{id}` | Teams |
| GET | `/venues`, `/venues/{id}` | Venues |
| GET | `/seasons/{seasonId}/teams`, `/season-teams/{id}` | Season teams |
| GET | `/seasons/{seasonId}/matches`, `/matches/{id}` | Matches |
| GET | `/matches/{matchId}/results` | Published match results |
| GET | `/seasons/{seasonId}/standings` | Published season standings |
| GET | `/seasons/{seasonId}/leaderboard` | Leaderboard (rank computed at read) |

### Profile (authenticated)
| Method | Path | Description |
|---|---|---|
| GET | `/profile/me` | Get my profile (avatar, profile pic) |
| PUT | `/profile/me` | Update my avatar name + profile picture URL |

### Predictions (authenticated)
| Method | Path | Description |
|---|---|---|
| POST | `/matches/{matchId}/predictions` | Submit a match prediction (locks 1h before start) |
| GET | `/matches/{matchId}/predictions/me` | My match predictions |
| GET | `/matches/{matchId}/predictions` | All predictions (only after lock) |
| POST | `/seasons/{seasonId}/league-prediction` | Submit a league prediction (locks 4h before first match) |
| GET | `/seasons/{seasonId}/league-prediction/me` | My league prediction |
| GET | `/seasons/{seasonId}/league-prediction/all` | All (only after lock) |

### Admin (`ADMIN` role)
| Method | Path | Description |
|---|---|---|
| POST/PUT/DELETE | `/admin/leagues`, `/admin/leagues/{id}` | Manage leagues |
| POST/PUT/POST/DELETE | `/admin/leagues/{leagueId}/seasons`, `/admin/seasons/{id}`, `/admin/seasons/{id}/status` | Manage seasons + status transitions |
| POST/PUT/DELETE | `/admin/teams`, `/admin/venues` | Manage teams / venues |
| POST/PUT/DELETE | `/admin/seasons/{seasonId}/teams`, `/admin/season-teams/{id}` | Manage season teams |
| POST/PUT/DELETE | `/admin/seasons/{seasonId}/matches`, `/admin/matches/{id}/reschedule`, `/admin/matches/{id}` | Manage matches |
| POST | `/admin/matches/{matchId}/results` | Publish a match result (triggers scoring) |
| POST | `/admin/seasons/{seasonId}/standings` | Publish final standings |
| POST | `/admin/notifications/bulk` | Bulk message selected users |

Points are never accepted via the API — the system computes all scores.

## Profiles

`SPRING_PROFILES_ACTIVE` selects which `application-{profile}.properties` loads.
Available: `dev`, `prod`, `test`.

## Run tests

Unit + web-slice tests (no Docker required):

```bash
./mvnw test
```

Full suite including integration tests against a real Postgres (requires a running
Docker daemon — uses Testcontainers):

```bash
./mvnw verify
```

The integration tests (`*IT`) exercise behavior only a real Postgres can: the
prediction-lock trigger, native enums, and the set-based scoring query.

Run a single test class (or one integration test):

```bash
./mvnw test -Dtest=ScoringServiceImplTest
./mvnw verify -Dit.test=PredictionLockTriggerIT
```

## Code coverage

Coverage is measured with JaCoCo. A full `verify` run merges unit + integration
coverage and writes an HTML report:

```bash
./mvnw clean verify
open target/site/jacoco/index.html        # macOS; otherwise open the file in a browser
```

Report location: `target/site/jacoco/index.html` (click any package/class to see
covered vs missed lines). For a quick unit-only report without Docker:

```bash
./mvnw clean test jacoco:report
```

Note: the merged report is produced in the `verify` phase, so `./mvnw test` alone
does not generate it — use one of the commands above.
