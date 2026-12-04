# Backend: how it works

Spring Boot 4 (Java 21) REST API over PostgreSQL. The React app talks to it only through `/api/**` with a JWT.
For setup and the API table see the [project README](../README.md).

## The big picture

```
React ──HTTP+JWT──▶ controller ──▶ service ──▶ repository ──▶ PostgreSQL
                       │              │             (Spring Data JPA)
                       │              └─ business rules: who may accept, swapping rooms, end date
                       └─ URL + JSON shape only; returns DTOs, never entities
```

* **Controllers** read the request, find the logged-in user (`CurrentUser`) and call one service method.
* **Services** hold every rule and own the transaction (`@Transactional`). A swap is one transaction:
  either both rooms change or neither does.
* **Repositories** are interfaces; Spring writes the SQL. Custom queries are JPQL `@Query`.
* **Entities** mirror the tables. **DTOs** (`Dtos.java`) are what the JSON looks like, built by `Mapper`.
* **Flyway** creates the tables from `V1__init.sql`; Hibernate only checks (`ddl-auto=validate`) that the
  entities match. So the SQL file is the single source of truth for the schema.

## What happens on…

**Startup**
1. Spring reads `application.properties`, which imports `backend/.env`.
2. Flyway runs `db/migration/V1__init.sql` if the database is empty.
3. `DataSeeder`: if `users` is empty, creates the `admin` account and, when `SEED_FILE` is set, imports that sheet
   with a random password per student (written once to `seed-credentials-*.csv`).
4. If `MS_CLIENT_ID` is set, `MicrosoftOAuthConfig` registers Microsoft sign-in.

**Login (password)** `POST /api/auth/login` → `AuthService.login` finds the user by roll number (or email),
checks the bcrypt hash in `accounts` (provider `credential`), and `TokenService` returns an access token +
refresh token (see below). The frontend sends the access token as `Authorization: Bearer …` on every call.

**Login (Microsoft)** The button links to `/oauth2/authorization/microsoft` → Microsoft login page →
back to `/login/oauth2/code/microsoft` → `MicrosoftLoginSuccessHandler` finds the user (by the Microsoft
account id, or the first time by email), saves the `microsoft` row in `accounts`, and redirects to
`FRONTEND_URL/oauth/callback#accessToken=…&refreshToken=…`. From then on it is the same as a password login.

**Every API call** `SecurityConfig.apiChain` checks the JWT (signature + expiry). `/api/admin/**` needs the
`ADMIN` role. `CurrentUser` turns the token's subject (user id) back into a `User`.

**Raise a request** `POST /api/requests` → `RequestService.create`: end date not passed, student has no
other pending request, the target exists (a room needs a floor), not their own room. Saves a
`room_change_request` row with `from_*` = their current room.

**Accept** `POST /api/requests/{id}/accept` → `RequestService.accept`: locks the request and both
allocation rows (`SELECT … FOR UPDATE`, so two students can't accept the same request at once), checks the
acceptor's room matches `to_*`, swaps the two `hostel_room_allocation` rows, fills `to_floor/to_room`
with the room received, marks it `ACCEPTED`, and closes the acceptor's own pending request (it described
their old room).

**Import** `POST /api/admin/allocations/import` → `ImportService` validates every row first (nothing is
saved if one row is bad), creates missing students with the default password, re-allocates rooms, and
closes pending requests of students whose room changed.

## Access token + refresh token

Login (password or Microsoft) returns **two tokens**:

| | Access token | Refresh token |
|---|---|---|
| What | Signed JWT (HS256, `JWT_SECRET`) | 43 random characters |
| Lives | `ACCESS_TOKEN_MINUTES` (15) | `REFRESH_TOKEN_DAYS` (7) |
| Sent to | Every API call: `Authorization: Bearer <accessToken>` | Only `POST /api/auth/refresh` and `/api/auth/logout` |
| Stored on server | Nowhere: checked by signature only | SHA-256 hash in `refresh_tokens` (a stolen DB can't log anyone in) |

```
login ──▶ {accessToken, refreshToken, tokenType:"Bearer", expiresIn:900, user}
API call with expired access token ──▶ 401
POST /api/auth/refresh {refreshToken} ──▶ new pair; the used refresh token is revoked (works once)
POST /api/auth/logout  {refreshToken} ──▶ refresh token revoked
PUT  /api/me/password ──▶ every refresh token of the user revoked, new pair for this session
```

Why two: a short access token limits the damage if it leaks (useless after 15 min) and is fast to check (no DB
query). The refresh token keeps the student signed in for a week and *can* be revoked, because it is in the
database. Rotation means a copied refresh token stops working as soon as either party uses it.

The frontend (`frontend/src/api.js`) stores both in `localStorage`. On a 401 it calls `/api/auth/refresh` once
(shared by all calls running at that moment, since each refresh token works only once), retries the request,
and signs out if the refresh also fails.

| Piece | Where |
|---|---|
| Create the access token (claims: `sub` = user id, `rollNo`, `name`, `email`, `roles`) | `service/JwtService` |
| Create / rotate / revoke refresh tokens | `service/TokenService` |
| `refresh_tokens` table | `db/migration/V2__refresh_tokens.sql`, `entity/RefreshToken`, `repository/RefreshTokenRepository` |
| Endpoints `/api/auth/login`, `/refresh`, `/logout` | `controller/AuthController` |
| Verify the access token on `/api/**`; `roles` → `ROLE_ADMIN`/`ROLE_STUDENT` | `config/SecurityConfig` (`apiChain`, `jwtDecoder`, `jwtAuthConverter`) |
| Token → logged-in `User` | `security/CurrentUser` |

Changing `JWT_SECRET` invalidates all access tokens immediately; refresh tokens still work and hand out new ones.

## Configuration and .env

Spring Boot does **not** read `.env` files by default. That is why a `backend/.env` used to be ignored
and the defaults in `application.properties` were used instead. This line fixes it:

```properties
spring.config.import=optional:file:.env[.properties],optional:file:backend/.env[.properties]
```

* `[.properties]` tells Spring to parse `.env` as a properties file, so its keys (`DB_URL`, …) fill the
  `${DB_URL:default}` placeholders.
* Two paths so it works whether you start from `backend/` (IntelliJ, `mvnw`) or from the project root.
* `optional:` means a missing file is fine (e.g. on a server that uses real environment variables).
* Values must **not** be quoted: in properties format `DB_URL="jdbc:…"` keeps the quotes as part of the URL.
* Real environment variables override `.env`. Tests ignore it (they have their own `application.properties`).

## Why each file exists

### Root of `backend/`
| File | Why |
|---|---|
| `pom.xml` | Maven build: Spring Boot web, security, OAuth2 client + resource server (JWT), JPA, Flyway, PostgreSQL driver, Lombok, Swagger UI; embedded PostgreSQL for tests |
| `mvnw`, `mvnw.cmd`, `.mvn/` | Maven wrapper: builds with the right Maven version without installing it |
| `.env` | Your local secrets (DB password, JWT secret, Microsoft keys). Git-ignored |
| `.env.example` | Template listing every variable `.env` can set. Safe to commit |
| `data/` | Your local copy of the real allocation sheet for `SEED_FILE`. Git-ignored |
| `Dockerfile`, `.dockerignore` | Builds the image Render runs (Maven build, then a small Java 21 runtime capped for 512 MB) |
| `.gitignore`, `.gitattributes` | Keep `target/`, IDE files and `.env` out of git; normalise line endings |
| `HELP.md` | Generated by Spring Initializr, not used. Safe to delete |

### `src/main/resources`
| File | Why |
|---|---|
| `application.properties` | All settings, each as `${ENV_VAR:default}` so `.env`/environment can override |
| `db/migration/V1__init.sql` | The schema: `users`, `accounts`, `hostel_room_allocation`, `room_change_request`, `app_settings`. Flyway runs it once |
| `db/migration/V2__refresh_tokens.sql` | Adds `refresh_tokens`. A separate file because V1 was already applied to the database: Flyway never re-runs or allows edits to an applied migration (it checks a checksum), so changes go in a new numbered file |
| `db/migration/V3__must_change_password.sql` | `users.must_change_password`: set for students on an emailed random password |

### `config/`
| File | Why |
|---|---|
| `AppProperties` | Typed view of the `app.*` settings (frontend URL, JWT, seed, Microsoft) instead of scattered `@Value`s |
| `SecurityConfig` | Two filter chains: stateless JWT for `/api/**`, and the browser chain for the Microsoft redirect flow. Also CORS, password hashing, JWT encoder/decoder |
| `MicrosoftOAuthConfig` | Registers "Sign in with Microsoft" from `MS_CLIENT_ID/SECRET/TENANT_ID`; skipped entirely when the client id is empty, which also hides the button |
| `ClockConfig` | One UTC clock for the end-date check, so "now" comes from one place (a test could swap in a fixed clock) |

### `controller/` (URLs only)
| File | Why |
|---|---|
| `AuthController` | Login, which login buttons to show, my profile/dashboard, change password |
| `HostelController` | Browse hostels and floors; public end-date settings |
| `RequestController` | Raise / list / accept / reject / cancel requests; my swap history |
| `AdminController` | Admin-only: stats, end date, all requests, close a request, CSV import/export |

### `service/` (the rules)
| File | Why |
|---|---|
| `AuthService` | Checks passwords, changes passwords |
| `TokenService` | Issues the access + refresh token pair; refresh (rotation), logout, sign-out-everywhere |
| `JwtService` | Creates the signed access token (JWT) |
| `RequestService` | Request lifecycle and the room swap; the only code that changes rooms besides import |
| `QueryService` | Read-only views (dashboard, inbox, history, floors, stats), kept apart from the code that writes |
| `SettingsService` | End date and announcement; `requireOpen()` blocks requests after the end date |
| `ImportService` | Reads/writes the allocation CSV in the college's own format |
| `CsvUtil` | Tiny CSV parser (quoted fields, commas inside names) so no extra library is needed |
| `DataSeeder` | First-start data: the admin account and, locally, the sheet from `SEED_FILE` |
| `PasswordGenerator` | Random first-login passwords like `k7Rm-Q2xv-9pTb` |

### `entity/` (tables and values)
| File | Why |
|---|---|
| `User`, `Account` | `users` and `accounts`: a person, and the ways they can sign in (password, Microsoft) |
| `RoomAllocation` | `hostel_room_allocation`: who lives in which room |
| `ChangeRequest` | `room_change_request`, plus `matches(room)`: can this room's occupant accept it? |
| `AppSettings` | The single `app_settings` row (end date, announcement) |
| `RefreshToken` | A row of `refresh_tokens` (hash, expiry, revoked) |
| `Hostel`, `Role`, `RequestStatus` | Fixed value lists, stored as text and checked by the database too |
| `TargetType` | HOSTEL / FLOOR / ROOM. Not a column: worked out from which `to_*` fields are set |
| `RoomCode` | Parses the college's room codes (`B521A` → Bhaskara, floor 5, room `521A`) |
| `Timestamps` | Shared `created_at` / `updated_at` for `users` and `accounts` |

### Other packages
| File | Why |
|---|---|
| `repository/*Repository` | Database access per table. `lockById` / `lockByUserIds` take row locks for safe swaps |
| `dto/Dtos` | Every JSON request/response shape in one file, so the API contract is easy to read |
| `dto/Mapper` | Entity → JSON conversion (labels like `B521A`, who occupies a target room) |
| `exception/ApiException` | Throw with an HTTP status (400/403/404/409) from anywhere in a service |
| `security/PasswordChangeInterceptor`, `config/WebConfig` | While the token says `mustChangePassword`, every API call except profile and password change gets 403 |
| `exception/GlobalExceptionHandler` | Turns any error into `{"status", "detail"}` JSON the frontend can show |
| `security/CurrentUser` | Gets the logged-in `User` from the JWT |
| `security/MicrosoftLoginSuccessHandler` | After Microsoft login: link the account, store tokens, send our JWT to the frontend |
| `EsdApplication` | The `main` method |

### Tests (`src/test`)
| File | Why |
|---|---|
| `EmbeddedPostgresConfig` | Starts a real throwaway PostgreSQL for tests, so the SQL constraints are really tested and no installed DB or Docker is needed |
| `EsdApplicationTests` | End-to-end API tests: seed data, login, every request type, swaps, end date, import/export |
| `MicrosoftOAuthTests` | Proves that setting only the three `MS_*` values turns Microsoft sign-in on |
| `resources/application.properties` | Test settings (fixed JWT secret, shared seed password) |
| `resources/seed/test-allocation.csv` | **Fake** students (real room codes, made-up names) so tests never touch real data |
