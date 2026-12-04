# Hostel Room Swap Portal (ESD mini-project 7.2)

M.Tech students were randomly allocated rooms in **Lilavati** and **Bhaskara** for the campus move. This portal lets them
swap: a student raises a request, the matching student accepts or rejects it on login, and accepted swaps update the
allocation and cascade to everything else.

| Part | Tech | Folder |
|---|---|---|
| Backend | Spring Boot 4.2, Java 21, Spring Security (JWT + Microsoft OAuth2), JPA | `backend/` |
| Database | PostgreSQL | |
| Frontend | React 19 + Vite | `frontend/` |

## Features

1. **Login** with roll number (username) or `@iiitb.ac.in` email plus password, or **Sign in with Microsoft** (Azure AD / Entra ID).
   Every student gets **their own random password** (emailed by the hostel office) and must choose a new one on first login.
2. **Hostels**: Lilavati and Bhaskara, browsed by floor and room with the current occupant.
3. **Change requests** to: any room in the other hostel (cross block), any room on a floor, a specific room, or a specific student.
   - Everyone whose room matches sees it in their Inbox and can **accept**, which swaps the two rooms immediately.
   - The occupant of a specifically requested room can **reject** it.
4. **History**: one open request per student. Once it is answered they can raise the next one. Accepted requests are the swap history.
5. **End date** set by the college. After it, nobody can raise or accept a request. The college can still close leftover pending requests.

## Database

The schema is in `backend/src/main/resources/db/migration/V1__init.sql` and is applied by Flyway on startup.

| Table | Purpose |
|---|---|
| `users` | One row per student or admin: roll_no, email (NULL if the sheet has none), name, email_verified, role |
| `accounts` | How a user signs in: `credential` (roll no + password hash) or `microsoft` (Azure object id + tokens) |
| `hostel_room_allocation` | Current room of each student: `user_id`, `hostel`, `floor`, `room` (e.g. `521A`). One student per room |
| `room_change_request` | `created_by`, `to_hostel`, `to_floor` (optional), `to_room` (optional, needs a floor), plus `from_*`, `status`, `accepted_by`, `created_at`, `resolved_at` |
| `app_settings` | Single row with the end date and an announcement |

`room_change_request` statuses: `PENDING`, `ACCEPTED`, `REJECTED`, `CANCELLED`, and `CLOSED`.
`CLOSED` is set automatically when a student's room changed through someone else's request.

A request's target is just which `to_*` columns are filled: only `to_hostel` = any room in that hostel,
plus `to_floor` = any room on that floor, plus `to_room` = that room. When it is accepted, `to_floor`/`to_room` are set to the
room actually received and `from_*` keeps the room given up, so accepted rows are the swap history.

Rooms follow the college's codes: `B521A` = **B**haskara, floor **5**, room `521A`.
`(hostel, room)` is unique and checked at commit, so a swap updates both rows directly.

## Run locally

### 1. Database
```sql
CREATE DATABASE hostel_swap;
```

### 2. Backend
```powershell
cd backend
copy .env.example .env   # fill in DB_PASSWORD, JWT_SECRET (and MS_* for Microsoft sign-in)
./mvnw spring-boot:run
```
The backend reads `backend/.env` itself (see [backend/README.md](backend/README.md#configuration-and-env)).
Write `KEY=value` lines **without quotes**. Real environment variables override the file.
Flyway creates the tables. On an **empty** database:

- The admin account `admin` is created with `ADMIN_PASSWORD` (or a random one printed once in the log).
- If `SEED_FILE` is set (e.g. `file:data/allocation.csv`), that sheet is loaded. Each student gets a random password,
  written once to `backend/seed-credentials-<time>.csv`. Email them and delete the file.

**Real student data is never committed.** Keep the college sheet in `backend/data/` (git-ignored). On a server, leave
`SEED_FILE` empty and upload the sheet from **Admin → Import / export** (see [Deployment](#deployment)).

A newer sheet from the college can be uploaded from **Admin → Import / export**. Swagger UI: http://localhost:8080/swagger-ui.html

Tests start a throwaway embedded PostgreSQL, so they need no local database or Docker: `./mvnw test`.

### 3. Frontend
React 19 + Vite, styled with **Tailwind CSS v4 + shadcn/ui** (components in `frontend/src/components/ui`, theme in `src/index.css`, light only).
Login has **Student** and **Admin** tabs; *New request* is a dialog (`src/new-request.jsx`) opened from the top bar, Home, Hostels and Available swaps.
Add more shadcn components with `npx shadcn@latest add <name>` (then check the import is `@/lib/utils`).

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
| `JWT_SECRET` | *(required)* | Signs access tokens. 32+ random chars; the app refuses to start without it |
| `ACCESS_TOKEN_MINUTES`, `REFRESH_TOKEN_DAYS` | 15, 7 | Access token life; how long a student stays signed in |
| `FRONTEND_URL` | http://localhost:5173 | Where Microsoft login redirects back to |
| `CORS_ORIGINS` | http://localhost:5173 | Comma-separated allowed origins (add the deployed frontend URL) |
| `EMAIL_DOMAIN` | iiitb.ac.in | Only this email domain may log in |
| `SEED_FILE` | empty | Sheet loaded into an empty database (local only) |
| `SEED_STUDENT_PASSWORD` | empty | Shared password instead of random ones (tests/demos only, never real students) |
| `ADMIN_USERNAME`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` | admin, hostel.office@iiitb.ac.in, *random* | Office account, created on first start |
| `MS_CLIENT_ID`, `MS_CLIENT_SECRET`, `MS_TENANT_ID` | empty (button hidden) | Microsoft login. Turns on by itself when `MS_CLIENT_ID` is set |

### Microsoft login setup
Everything is already wired; only the three credentials are needed.

1. Azure portal → **Microsoft Entra ID → App registrations → New registration**.
   Supported account types: *Accounts in this organizational directory only* (IIITB).
   Redirect URI: platform **Web**, `http://localhost:8080/login/oauth2/code/microsoft`
   (add the deployed backend's `https://<host>/login/oauth2/code/microsoft` too).
2. From the app's **Overview** copy *Application (client) ID* → `MS_CLIENT_ID` and *Directory (tenant) ID* → `MS_TENANT_ID`.
3. **Certificates & secrets → New client secret**, copy its **Value** (not the Secret ID) → `MS_CLIENT_SECRET`.
4. Put the three lines in `backend/.env` and restart. No profile or other setting is needed.
   API permissions: the default *Microsoft Graph → User.Read* is enough (sign-in uses `openid profile email`).
5. The login page shows the Microsoft button automatically. Microsoft sign-in works for students whose email is in the allocation sheet (add an `Email` column); it links automatically and marks the email verified.

The college IT team usually has to create this app registration.

## Deployment

Frontend and backend are deployed **separately** from this one repo:

| Part | Host (free) | From folder | URL example |
|---|---|---|---|
| Frontend (static) | Vercel | `frontend/` | `https://hostel-swap.vercel.app` |
| Backend (Docker) | Render | `backend/` | `https://hostel-swap-api.onrender.com` |
| Database | Neon PostgreSQL | – | `ep-xxx.aws.neon.tech` |

The free Render service sleeps after ~15 min idle; the first API call then takes 30–60 s. The frontend stays fast.

### 1. Database: Neon
1. neon.tech → new project (region near Render's, e.g. Singapore), database `neondb`.
2. Copy the **direct** connection string (not the "pooled" one). It looks like
   `postgresql://USER:PASSWORD@ep-xxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require`. Split it into:
   - `DB_URL` = `jdbc:postgresql://ep-xxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require` (drop `channel_binding=...` if present)
   - `DB_USERNAME` = `USER`, `DB_PASSWORD` = `PASSWORD`

Tables are created by the backend on its first start.

### 2. Backend: Render
1. render.com → **New → Blueprint** → this repo. It reads `render.yaml` (Docker, root `backend/`, free plan).
2. Fill in the asked values: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_PASSWORD`,
   `FRONTEND_URL` and `CORS_ORIGINS` (both = the Vercel URL; you can set them after step 3). `JWT_SECRET` is generated.
   Leave the `MS_*` values empty unless Microsoft sign-in is set up.
3. Deploy. Check `https://<service>.onrender.com/api/settings` returns JSON.

### 3. Frontend: Vercel
1. vercel.com → **Add New → Project** → this repo → **Root Directory: `frontend`** (Vite is detected; `vercel.json` handles page refreshes).
2. Environment variable `VITE_API_URL` = the Render URL (no trailing slash). Deploy.
3. Put the Vercel URL into Render's `FRONTEND_URL` and `CORS_ORIGINS`, and redeploy the backend.

### 4. Load the students and send passwords
1. Open the Vercel URL → **Admin** tab → `admin` + your `ADMIN_PASSWORD`.
2. **Import / export** → upload the college sheet. The browser downloads `student-passwords.csv`
   (`room,name,roll_no,email,password`), the **only copy** of the passwords. Only hashes are stored.
3. Email each student their own row (Gmail/Outlook mail merge, or one by one), then delete the file.
4. Students sign in with roll number + that password and must set their own before they can use the app.
5. Lost password? **Import / export → Reset a student's password** gives a new one (shown once).

Both Render and Vercel redeploy automatically on every push to `main` (each only when its folder changed).

## Allocation CSV format
The college sheet imports as is:
```
Rooms for MT2026,Name,Roll Number
L103A,Asha Example,MT2026XXX
B568A,Ravi Example,MT2026YYY
```
Columns are found by header (any column starting with `room`, `roll`, `name`, and an optional `email`), in any order.
Students are matched by roll number, and new students get the default password. If any row is invalid, nothing is imported. Open requests of students whose room changed are closed.
Export writes `room,name,roll_no,email`, which can be imported back.

## API (for the existing frontend)

All endpoints are JSON under `/api`. Send `Authorization: Bearer <token>` except for `/auth/*` and settings.
Errors are `{"status": 409, "detail": "human readable message"}`.

| Method | Path | Notes |
|---|---|---|
| POST | `/auth/login` | `{username, password, role?}` (`role` = `STUDENT`/`ADMIN`, the login tab picked; other accounts are refused) → `{accessToken, refreshToken, tokenType, expiresIn, user}`. Username = roll no or college email |
| POST | `/auth/refresh` | `{refreshToken}` → new pair (the old refresh token stops working) |
| POST | `/auth/logout` | `{refreshToken}` → 204, refresh token revoked |
| GET | `/auth/providers` | Whether the Microsoft button should show |
| GET | `/me`, `/me/dashboard` | Profile with room; dashboard with deadline and open request |
| PUT | `/me/password` | `{currentPassword, newPassword}` → new token pair; other sessions signed out |
| GET | `/settings` | End date, announcement, `windowOpen` |
| GET | `/hostels` | Hostels with floors |
| GET | `/hostels/{LILAVATI\|BHASKARA}/floors/{n}` | Rooms on a floor with occupant |
| POST | `/requests` | `{toHostel, toFloor?, toRoom?}` (`toRoom` needs `toFloor`; `521A` or `B521A`) or `{targetRollNo}` |
| GET | `/requests/mine`, `/requests/incoming`, `/requests/responded`, `/requests/{id}` | |
| POST | `/requests/{id}/accept`, `/requests/{id}/reject`, `/requests/{id}/cancel` | |
| GET | `/history/me` | Accepted swaps where I was either side |
| **Admin** | `/admin/...` | `stats`, `PUT settings` (`{requestDeadline, announcement}`), `requests?status=`, `requests/{id}/reject` (close), `allocations/import` (multipart `file`), `allocations/export` |

### Moving the deployed JSON frontend to this backend
Convert the friend's JSON allocation into the CSV above and import it. Then replace the JSON reads with the endpoints
in the table, and add the deployed frontend's URL to `CORS_ORIGINS` and `FRONTEND_URL`.
