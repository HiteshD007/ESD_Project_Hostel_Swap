# Hostel Room Swap Portal (ESD mini-project 7.2)

M.Tech students are allocated rooms in **Lilavati** and **Bhaskara**. This portal lets them swap: a student sends a
swap request, and a matching student accepts or declines it.

| Part | Tech | Folder |
|---|---|---|
| Backend | Spring Boot 4, Java 21, Spring Security (JWT + Google OAuth2), JPA | `backend/` |
| Database | MySQL 8.0.19+ | `backend/db/` |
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

Database scripts in `backend/db/`, run in this order:

| Script | What it does |
|---|---|
| `create_tables.sql` | Drops and creates the five tables: columns, primary keys, NOT NULL, defaults |
| `alter_tables.sql` | Adds foreign keys, UNIQUE and CHECK constraints, indexes |
| `insert_data.sql` | Inserts the 153 students, a password account for each, and their current rooms |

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
```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS hostel_swap"
cmd /c "mysql -u root -p hostel_swap < backend/db/create_tables.sql"
cmd /c "mysql -u root -p hostel_swap < backend/db/alter_tables.sql"
cmd /c "mysql -u root -p hostel_swap < backend/db/insert_data.sql"
```
Every student signs in with roll number or `first_name.second_name@gmail.com` (first two words of the name,
lower case; a repeat gets a number) and the password `Welcome@123`.
Running the three scripts again resets the database to the original allocation.

### 2. Backend
```powershell
cd backend
copy .env.example .env   # fill in DB_PASSWORD, JWT_SECRET (and GOOGLE_* for Google sign-in)
./mvnw spring-boot:run   # http://localhost:8080, Swagger UI at /swagger-ui.html
```
Write `.env` lines as `KEY=value` **without quotes**. Real environment variables override the file.

Tests need the local MySQL server running (no Docker). Each test context creates its own throwaway database (`hostel_swap_test_xxxxxxxx`), builds it with the same `backend/db` scripts plus fake students, and drops it afterwards, so the real `hostel_swap` is never touched: `./mvnw test`. It logs in with `DB_USERNAME` / `DB_PASSWORD` from `backend/.env`.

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
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | localhost:3306/hostel_swap, root / root | MySQL |
| `JWT_SECRET` | *(required)* | Signs access tokens. 32+ random characters; the app refuses to start without it |
| `ACCESS_TOKEN_MINUTES`, `REFRESH_TOKEN_DAYS` | 15, 7 | Access token life; how long a student stays signed in |
| `FRONTEND_URL` | http://localhost:5173 | Where Google sign-in redirects back to |
| `CORS_ORIGINS` | http://localhost:5173 | Comma-separated allowed origins |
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
