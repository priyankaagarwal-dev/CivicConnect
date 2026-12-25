# CivicConnect

CivicConnect is a web app for reporting local infrastructure issues (potholes, garbage, water leaks, drainage problems, broken streetlights, sanitation) and tracking them until a city department closes them out.

It started from the UI and workflow of [Prabhatyadav92/civicConnect](https://github.com/Prabhatyadav92/civicConnect), keeping the React + Vite + Leaflet frontend feel while replacing the original Node/Express + MongoDB server with a **Spring Boot 3 + MySQL 8** backend.

## How it works

```text
React + Vite + Tailwind (frontend/)
  └─ Axios (JWT Bearer + 401 handler)
       └─ /api proxy in dev (or VITE_API_URL in prod)
            └─ Spring Boot 3 REST API (backend/)
                 ├─ Spring Security 6 + jjwt + BCrypt(12)
                 ├─ Flyway migrations (V1 schema, V2 department seed)
                 ├─ Local disk image storage (MIME + magic-byte check, UUID names)
                 └─ MySQL 8.x
```

### Roles
- **Citizen (`ROLE_CITIZEN`)**: Sign up from the UI, view their own stats and reports, submit complaints with up to 4 photos (JPEG/PNG/WebP, 5 MB max each) and an OpenStreetMap pin + landmark/address, and follow the status timeline.
- **Admin (`ROLE_ADMIN`)**: View all complaints, filter by status/category/department or search by title/ticket/address, inspect photos and coordinates, reassign complaints to another department, and move reports through the status lifecycle with notes.

Public registration always assigns `ROLE_CITIZEN`. Admin accounts are provisioned through environment variables (`CIVIC_BOOTSTRAP_ADMIN_*`) or directly in the database so there is no hardcoded default password in the repo.

### Status lifecycle
- `SUBMITTED` -> `UNDER_REVIEW`, `IN_PROGRESS`, or `REJECTED`
- `UNDER_REVIEW` -> `IN_PROGRESS`, `RESOLVED`, or `REJECTED`
- `IN_PROGRESS` -> `RESOLVED` or `REJECTED`
- `RESOLVED` and `REJECTED` are terminal (further changes return `409 Conflict`)
- Rejecting a complaint requires a note explaining why (`400 Bad Request` otherwise)

### Why a few things look different from the reference repo
- **Backend stack**: Built in Java 17+ / Spring Boot 3.4 / Maven / MySQL 8 with Flyway instead of Express + MongoDB.
- **Category & status names**: Uses explicit uppercase enums (`ROAD_POTHOLE`, `GARBAGE`, `WATER_SUPPLY`, `DRAINAGE`, `STREETLIGHTS`, `SANITATION`, `OTHER` and `SUBMITTED`, `UNDER_REVIEW`, `IN_PROGRESS`, `RESOLVED`, `REJECTED`).
- **Media handling**: Images only (JPEG, PNG, WebP) verified by magic bytes rather than trusting the file extension or client MIME header. Files are saved with UUID names and served with `X-Content-Type-Options: nosniff`.
- **Password reset**: Deferred because there is no SMTP server configured yet. The app omits stubbed reset endpoints rather than pretending to send email.

## Project structure

```text
civicconnect/
├── backend/                  # Spring Boot 3.4 + Maven + Flyway + MySQL 8
│   ├── src/main/java/com/civicconnect/
│   │   ├── config/           # CORS, JWT/storage props, optional admin bootstrap
│   │   ├── controller/       # REST endpoints
│   │   ├── dto/              # Request/response records
│   │   ├── entity/           # User, Department, Complaint, ComplaintStatusHistory + enums
│   │   ├── exception/        # @RestControllerAdvice JSON error handler
│   │   ├── repository/       # Spring Data JPA repositories
│   │   ├── security/         # SecurityFilterChain, JWT filter/service, BCrypt
│   │   └── service/          # Auth, meta, complaints, file storage
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/     # V1__init_schema.sql, V2__seed_departments.sql
│   ├── src/test/             # Unit + MockMvc tests (H2 MySQL mode + Flyway)
│   └── pom.xml
├── frontend/                 # React 18 + JavaScript + Vite + Tailwind + Leaflet
│   ├── src/components/       # AuthShell, Layout, LocationMap, StatusBadge, StatusTrack
│   ├── src/context/          # AuthContext
│   ├── src/lib/              # Meta cache, status colors, date formatting
│   ├── src/pages/            # AuthPage, MyReports, NewReport, ReportDetail, Dashboard
│   └── src/services/         # Axios client + auth, meta, complaint services
├── docs/repo-audit.md        # Notes from auditing Prabhatyadav92/civicConnect
├── .env.example
└── README.md
```

## Database schema summary

| Table | Purpose | Key columns & constraints |
|---|---|---|
| `departments` | 7 seeded municipal teams for category routing | `id` PK, `name` unique, `slug` unique |
| `users` | Citizen and admin accounts | `id` PK, `email` unique, `password_hash`, `role`, optional `department_id` FK |
| `complaints` | Reported issues with coordinates | `id` PK, `ticket_id` unique, `category`, `status`, `latitude`/`longitude` `DECIMAL(10,7)`, `address`, `reporter_id` FK, `department_id` FK, `resolved_at` |
| `complaint_images` | Ordered image attachments (0–4 per complaint) | `(complaint_id, sort_order)` PK, `stored_filename` unique, `content_type`, `file_size` |
| `complaint_status_history` | Append-only audit log of status changes & reassignments | `id` PK, `complaint_id` FK, `from_status`, `to_status`, `note`, `changed_by_id` FK, `created_at` |

## Environment variables

### Backend (`backend/.env.example`)
| Variable | Required | Default | Notes |
|---|---|---|---|
| `DB_URL` | Yes | — | JDBC MySQL URL (e.g. `jdbc:mysql://localhost:3306/civicconnect?...`) |
| `DB_USERNAME` | Yes | — | MySQL user |
| `DB_PASSWORD` | Yes | — | MySQL password |
| `JWT_SECRET` | Yes | — | Base64 key, at least 32 decoded bytes (`openssl rand -base64 32`) |
| `JWT_EXPIRATION_MS` | No | `86400000` | Token lifetime in ms (24h) |
| `SERVER_PORT` | No | `8080` | HTTP port |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173,http://127.0.0.1:5173` | Comma-separated origins |
| `UPLOAD_DIR` | No | `./uploads` | Directory for uploaded complaint images |
| `MAX_UPLOAD_FILES` | No | `4` | Max images per complaint |
| `MAX_FILE_SIZE_BYTES` | No | `5242880` | Max size per image (5 MB) |
| `CIVIC_BOOTSTRAP_ADMIN_NAME` | No | empty | Set all three `CIVIC_BOOTSTRAP_ADMIN_*` vars to create an admin on startup |
| `CIVIC_BOOTSTRAP_ADMIN_EMAIL` | No | empty | Skipped if email already exists |
| `CIVIC_BOOTSTRAP_ADMIN_PASSWORD` | No | empty | Minimum 8 characters |

### Frontend (`frontend/.env.example`)
| Variable | Default | Notes |
|---|---|---|
| `VITE_API_URL` | empty | Leave blank in local dev to use Vite's `/api` proxy; set backend origin for production builds |
| `VITE_PROXY_TARGET` | `http://localhost:8080` | Proxy target for `vite dev` |
| `VITE_DEFAULT_CENTER` | `20.5937,78.9629` | Initial map center (`lat,lng`) before a pin is placed |

## Running locally

Prerequisites: Java 17+, Maven 3.9+, Node 18+, npm, and MySQL 8.x (or Docker).

### 1. Start MySQL
```bash
docker run --name civicconnect-mysql -e MYSQL_ROOT_PASSWORD=rootpass \
  -e MYSQL_DATABASE=civicconnect -e MYSQL_USER=civicconnect \
  -e MYSQL_PASSWORD=your_db_password -p 3306:3306 -d mysql:8.0
```

### 2. Run the backend
```bash
cd backend
export DB_URL="jdbc:mysql://localhost:3306/civicconnect?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME=civicconnect
export DB_PASSWORD=your_db_password
export JWT_SECRET="$(openssl rand -base64 32)"
# Optional initial admin account:
export CIVIC_BOOTSTRAP_ADMIN_NAME="City Admin"
export CIVIC_BOOTSTRAP_ADMIN_EMAIL="admin@example.com"
export CIVIC_BOOTSTRAP_ADMIN_PASSWORD="change_me_now"

mvn spring-boot:run
```
Flyway creates the tables and seeds the 7 departments automatically on startup. Hibernate runs in `validate` mode.

### 3. Run the frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`. Vite forwards `/api/*` requests to `http://localhost:8080`.

### 4. Tests & production build
```bash
cd backend && mvn test
cd ../frontend && npm run build
```

## API contract

All protected endpoints expect `Authorization: Bearer <token>`. Errors return `{ timestamp, status, error, message, path, fieldErrors? }`.

| Method | Endpoint | Auth | Notes |
|---|---|---|---|
| `GET` | `/api/meta` | Public | Categories, statuses, allowed transitions, departments |
| `GET` | `/api/departments` | Public | List of municipal departments |
| `POST` | `/api/auth/register` | Public | `{ name, email, password }` -> `201 { token, tokenType, expiresInMs, user }` (`ROLE_CITIZEN`) |
| `POST` | `/api/auth/login` | Public | `{ email, password }` -> `200 { token, tokenType, expiresInMs, user }` |
| `GET` | `/api/auth/me` | Authenticated | `200 { user }` |
| `POST` | `/api/complaints` | `ROLE_CITIZEN` | `multipart/form-data`: `title`, `description?`, `category`, `latitude`, `longitude`, `address?`, `images?` (0–4) |
| `GET` | `/api/complaints/mine` | `ROLE_CITIZEN` | Paginated list (`page`, `size`) |
| `GET` | `/api/complaints/mine/stats` | `ROLE_CITIZEN` | `{ total, pending, resolved, rejected, byStatus }` |
| `GET` | `/api/complaints` | `ROLE_ADMIN` | Filter by `status`, `category`, `departmentId`, `search`, `page`, `size` |
| `GET` | `/api/complaints/stats` | `ROLE_ADMIN` | `{ total, byStatus, byCategory, avgResolutionHours }` |
| `GET` | `/api/complaints/{id}` | Owner or `ROLE_ADMIN` | Full complaint with `images[]` and `statusHistory[]` |
| `PATCH` | `/api/complaints/{id}/status` | `ROLE_ADMIN` | `{ status, note? }` (`note` required for `REJECTED`) |
| `PATCH` | `/api/complaints/{id}/department` | `ROLE_ADMIN` | `{ departmentId, note? }` — reassigns and appends to history |
| `GET` | `/api/uploads/{filename}` | Public (UUID filename) | Serves image inline with `nosniff` header |

## Screenshots

_Add screenshots here after running locally:_
- `docs/screenshots/login.png` — Login / Create account screen
- `docs/screenshots/new-report.png` — Citizen report form with map pin and photo previews
- `docs/screenshots/my-reports.png` — Citizen dashboard and status progress tracks
- `docs/screenshots/admin-dashboard.png` — Admin queue, filters, and category summary
- `docs/screenshots/report-detail.png` — Report detail with evidence gallery, map, and history timeline

## Notes & current limitations
- Password reset (`forgot-password` / `reset-password`) is not wired yet since no mail provider is configured.
- Uploaded files live on the local filesystem (`UPLOAD_DIR`); move to S3-compatible object storage before deploying to ephemeral containers.
- Automated UI tests (Playwright/Vitest) are not included yet; backend logic and REST endpoints are covered by JUnit + MockMvc tests, and frontend is verified via Vite build + live API smoke tests.
