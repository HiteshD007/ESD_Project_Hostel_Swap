# Hostel Room Swap Portal (ESD mini-project 7.2)

M.Tech students are allocated rooms in **Lilavati** and **Bhaskara**. This portal lets them swap: a student sends a
swap request, and a matching student accepts or declines it.

| Part | Tech | Folder |
|---|---|---|
| Backend | Spring Boot 4, Java 21, Spring Security (JWT + Google OAuth2), JPA, Flyway | `backend/` |
| Database | PostgreSQL | |
| Frontend | React 19 + Vite, Tailwind CSS v4 + shadcn/ui | `frontend/` |

How the backend works, file by file: [backend/README.md](backend/README.md).

## Features

1. **Login** with roll number or email (`first_name.second_name@gmail.com`) plus password, or **Sign in with Google**
   using that same email.
2. **Swap requests**
   - **Send** a request for: any room in the other hostel, any room on a floor, a specific room, or a specific student.
     One open request per student; it can be cancelled.
   - **Accept**: everyone whose room matches sees it under *Available swaps*. Accepting swaps the two rooms immediately.
   - **Decline**: the occupant of a specifically requested room can decline it.

The app also has a Home page (my room, my open request), a Hostels page (rooms and occupants per floor) and
My requests (status of what I sent and answered).

## Database

Schema: `backend/src/main/resources/db/migration/V1__init.sql`, applied by Flyway on startup.

| Table | Purpose |
|---|---|
| `users` | One row per student: roll_no, email, name |
| `accounts` | How a user signs in: `credential` (password hash) or `google` (Google subject id) |
| `refresh_tokens` | SHA-256 hashes of refresh tokens (keep a student signed in; revoked on logout) |
| `hostel_room_allocation` | Current room of each student: `hostel`, `floor`, `room` (e.g. `521A`). One student per room |
| `room_change_request` | `created_by`, `to_hostel`, `to_floor` (optional), `to_room` (optional, needs a floor), `from_*`, `status`, `accepted_by` |

Request statuses: `PENDING`, `ACCEPTED`, `REJECTED` (declined), `CANCELLED`, and `CLOSED`
(set automatically when the requester's room changed by accepting someone else's request).

Rooms follow the college's codes: `B521A` = **B**haskara, floor **5**, room `521A`.

## Run locally

### 1. Database
```sql
CREATE DATABASE hostel_swap;
```

### 2. Backend
```powershell
cd backend
copy .env.example .env   # fill in DB_PASSWORD, JWT_SECRET (and GOOGLE_* for Google sign-in)
./mvnw spring-boot:run   # http://localhost:8080, Swagger UI at /swagger-ui.html
```
Write `.env` lines as `KEY=value` **without quotes**. Real environment variables override the file.

On an **empty** database the students are seeded from `backend/data/allocation.csv` (git-ignored):

- email: first two words of the name, lower case, letters only, `@gmail.com`
  (`Anurag Sharma` → `anurag.sharma@gmail.com`, `Pritam` → `pritam@gmail.com`; a repeat gets a number: `name.surname2@gmail.com`)
- password: `SEED_STUDENT_PASSWORD` (default `Welcome@123`) for everyone

To reseed, recreate the database and restart:
```sql
DROP DATABASE hostel_swap; CREATE DATABASE hostel_swap;
```

Tests start a throwaway embedded PostgreSQL, so they need no local database: `./mvnw test`.

### 3. Frontend
```powershell
cd frontend
copy .env.example .env   # VITE_API_URL=http://localhost:8080
npm install
npm run dev              # http://localhost:5173
```

## Environment variables (backend)

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | localhost / postgres | PostgreSQL |
| `JWT_SECRET` | *(required)* | Signs access tokens. 32+ random characters; the app refuses to start without it |
| `ACCESS_TOKEN_MINUTES`, `REFRESH_TOKEN_DAYS` | 15, 7 | Access token life; how long a student stays signed in |
| `FRONTEND_URL` | http://localhost:5173 | Where Google sign-in redirects back to |
| `CORS_ORIGINS` | http://localhost:5173 | Comma-separated allowed origins |
| `SEED_FILE` | file:data/allocation.csv | Sheet loaded into an empty database |
| `SEED_STUDENT_PASSWORD` | Welcome@123 | Password every seeded student gets |
| `SEED_EMAIL_DOMAIN` | gmail.com | Seeded emails are `first_name.second_name@<this>` |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | empty (button hidden) | Google sign-in. Turns on by itself when `GOOGLE_CLIENT_ID` is set |

### Google sign-in setup
1. [Google Cloud console](https://console.cloud.google.com/) → create a project → **APIs & Services → OAuth consent screen**:
   type *External*, fill in the app name and your email, and add the students' Gmail addresses as **test users**
   (while the app is in "Testing" only test users can sign in).
2. **APIs & Services → Credentials → Create credentials → OAuth client ID**, type **Web application**.
   Authorized redirect URI: `http://localhost:8080/login/oauth2/code/google`.
3. Copy the client ID and secret into `backend/.env` as `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`, and restart.
4. The login page shows **Sign in with Google**. It signs in the student whose email equals the Google account's
   (verified) email; the link is remembered after the first sign-in.

## Allocation CSV format
```
Rooms for MT2026,Name,Roll Number
L103A,Asha Example,MT2026XXX
B568A,Ravi Example,MT2026YYY
```
Columns are found by header (any column starting with `room`, `roll`, and `name`), in any order.
A bad row stops startup with a message.

## API

All endpoints are JSON under `/api`. Send `Authorization: Bearer <accessToken>` except for `/auth/*`.
Errors are `{"status": 409, "detail": "human readable message"}`.

| Method | Path | Notes |
|---|---|---|
| POST | `/auth/login` | `{username, password}` → `{accessToken, refreshToken, tokenType, expiresIn, user}`. Username = roll no or email |
| POST | `/auth/refresh` | `{refreshToken}` → new pair (the old refresh token stops working) |
| POST | `/auth/logout` | `{refreshToken}` → 204, refresh token revoked |
| GET | `/auth/providers` | Whether the Google button should show |
| GET | `/me`, `/me/dashboard` | Profile with room; dashboard with open request and number of matching swaps |
| GET | `/hostels` | Hostels with floors |
| GET | `/hostels/{LILAVATI\|BHASKARA}/floors/{n}` | Rooms on a floor with occupant |
| POST | `/requests` | `{toHostel, toFloor?, toRoom?}` (`toRoom` needs `toFloor`; `521A` or `B521A`) or `{targetRollNo}` |
| GET | `/requests/mine`, `/requests/incoming`, `/requests/responded`, `/requests/{id}` | |
| POST | `/requests/{id}/accept`, `/requests/{id}/reject` (decline), `/requests/{id}/cancel` | |
