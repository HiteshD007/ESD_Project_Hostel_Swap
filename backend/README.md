# Backend: how it works

Spring Boot 4 (Java 21) REST API over PostgreSQL. The React app talks to it only through `/api/**` with a JWT.
For setup and the API table see the [project README](../README.md).

## The big picture

```
React ──HTTP+JWT──▶ controller ──▶ service ──▶ repository ──▶ PostgreSQL
                       │              │             (Spring Data JPA)
                       │              └─ business rules: who may accept or decline, swapping rooms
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
2. Flyway runs `db/migration/V1__init.sql` on an empty database.
3. `DataSeeder`: if `users` is empty it loads `SEED_FILE`; each student gets `first_name.second_name@gmail.com`
   and the shared `SEED_STUDENT_PASSWORD`.
4. If `GOOGLE_CLIENT_ID` is set, `GoogleOAuthConfig` registers Google sign-in.

**Login (password)** `POST /api/auth/login` → `AuthService.login` finds the user by roll number (or email),
checks the bcrypt hash in `accounts` (provider `credential`), and `TokenService` returns an access token +
refresh token (see below). The frontend sends the access token as `Authorization: Bearer …` on every call.

**Login (Google)** The button links to `/oauth2/authorization/google` → Google login page →
back to `/login/oauth2/code/google` → `OAuthLoginSuccessHandler` finds the user (by the Google subject id, or the
first time by a verified email equal to the student's email), saves the `google` row in `accounts`, and redirects to
`FRONTEND_URL/oauth/callback#accessToken=…&refreshToken=…`. From then on it is the same as a password login.

**Every API call** `SecurityConfig.apiChain` checks the JWT (signature + expiry). `CurrentUser` turns the token's subject (user id) back into a `User`.

**Raise a request** `POST /api/requests` → `RequestService.create`: the student has no
other pending request, the target exists (a room needs a floor), not their own room. Saves a
`room_change_request` row with `from_*` = their current room.

**Accept** `POST /api/requests/{id}/accept` → `RequestService.accept`: locks the request and both
allocation rows (`SELECT … FOR UPDATE`, so two students can't accept the same request at once), checks the
acceptor's room matches `to_*`, swaps the two `hostel_room_allocation` rows, fills `to_floor/to_room`
with the room received, marks it `ACCEPTED`, and closes the acceptor's own pending request (it described
their old room).

**Decline** `POST /api/requests/{id}/reject` → `RequestService.reject`: only the occupant of a specifically
requested room may decline; the request becomes `REJECTED` and the requester can raise a new one.
Requests for a whole hostel or floor stay open for everyone else who matches.

**Cancel** `POST /api/requests/{id}/cancel`: the requester withdraws their own pending request.

## Access token + refresh token

Login (password or Google) returns **two tokens**:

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
```

Why two: a short access token limits the damage if it leaks (useless after 15 min) and is fast to check (no DB
query). The refresh token keeps the student signed in for a week and *can* be revoked, because it is in the
database. Rotation means a copied refresh token stops working as soon as either party uses it.

The frontend (`frontend/src/api.js`) stores both in `localStorage`. On a 401 it calls `/api/auth/refresh` once
(shared by all calls running at that moment, since each refresh token works only once), retries the request,
and signs out if the refresh also fails.

| Piece | Where |
|---|---|
| Create the access token (claims: `sub` = user id, `rollNo`, `name`, `email`) | `service/JwtService` |
| Create / rotate / revoke refresh tokens | `service/TokenService` |
| `refresh_tokens` table | `db/migration/V1__init.sql`, `entity/RefreshToken`, `repository/RefreshTokenRepository` |
| Endpoints `/api/auth/login`, `/refresh`, `/logout` | `controller/AuthController` |
| Verify the access token on `/api/**` | `config/SecurityConfig` (`apiChain`, `jwtDecoder`) |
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
| `.env` | Your local secrets (DB password, JWT secret, Google keys). Git-ignored |
| `.env.example` | Template listing every variable `.env` can set. Safe to commit |
| `data/` | Your local copy of the real allocation sheet for `SEED_FILE`. Git-ignored |
| `.gitignore`, `.gitattributes` | Keep `target/`, IDE files and `.env` out of git; normalise line endings |
| `HELP.md` | Generated by Spring Initializr, not used. Safe to delete |

### `src/main/resources`
| File | Why |
|---|---|
| `application.properties` | All settings, each as `${ENV_VAR:default}` so `.env`/environment can override |
| `db/migration/V1__init.sql` | The schema: `users`, `accounts`, `refresh_tokens`, `hostel_room_allocation`, `room_change_request`. Flyway runs it once |

### `config/`
| File | Why |
|---|---|
| `AppProperties` | Typed view of the `app.*` settings (frontend URL, JWT, seed, Google) instead of scattered `@Value`s |
| `SecurityConfig` | Two filter chains: stateless JWT for `/api/**`, and the browser chain for the Google redirect flow. Also CORS, password hashing, JWT encoder/decoder |
| `GoogleOAuthConfig` | Registers "Sign in with Google" from `GOOGLE_CLIENT_ID/SECRET`; skipped entirely when the client id is empty, which also hides the button |

### `controller/` (URLs only)
| File | Why |
|---|---|
| `AuthController` | Login, refresh, logout, which login buttons to show, my profile/dashboard |
| `HostelController` | Browse hostels and floors |
| `RequestController` | Raise / list / accept / decline / cancel requests |

### `service/` (the rules)
| File | Why |
|---|---|
| `AuthService` | Checks passwords |
| `TokenService` | Issues the access + refresh token pair; refresh (rotation), logout, sign-out-everywhere |
| `JwtService` | Creates the signed access token (JWT) |
| `RequestService` | Request lifecycle and the room swap; the only code that changes rooms |
| `QueryService` | Read-only views (dashboard, inbox, my requests, floors), kept apart from the code that writes |
| `CsvUtil` | Tiny CSV parser (quoted fields, commas inside names) so no extra library is needed |
| `DataSeeder` | Students from `SEED_FILE` (emails + shared password) on an empty database |

### `entity/` (tables and values)
| File | Why |
|---|---|
| `User`, `Account` | `users` and `accounts`: a person, and the ways they can sign in (password, Google) |
| `RoomAllocation` | `hostel_room_allocation`: who lives in which room |
| `ChangeRequest` | `room_change_request`, plus `matches(room)`: can this room's occupant accept it? |
| `RefreshToken` | A row of `refresh_tokens` (hash, expiry, revoked) |
| `Hostel`, `RequestStatus` | Fixed value lists, stored as text and checked by the database too |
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
| `exception/GlobalExceptionHandler` | Turns any error into `{"status", "detail"}` JSON the frontend can show |
| `security/CurrentUser` | Gets the logged-in `User` from the JWT |
| `security/OAuthLoginSuccessHandler` | After Google login: link the account by email, send our JWT to the frontend |
| `EsdApplication` | The `main` method |

### Tests (`src/test`)
| File | Why |
|---|---|
| `EmbeddedPostgresConfig` | Starts a real throwaway PostgreSQL for tests, so the SQL constraints are really tested and no installed DB or Docker is needed |
| `EsdApplicationTests` | End-to-end API tests: seed data, login, every request type, accept / decline / cancel, seeded emails |
| `GoogleOAuthTests` | Proves that setting `GOOGLE_CLIENT_ID/SECRET` turns Google sign-in on |
| `resources/application.properties` | Test settings (fixed JWT secret, shared seed password) |
| `resources/seed/test-allocation.csv` | **Fake** students (real room codes, made-up names) so tests never touch real data |
