# Reference Repository Audit (`Prabhatyadav92/civicConnect`)

> Audited on **2026-12-25** from `https://github.com/Prabhatyadav92/civicConnect` (commit HEAD cloned locally to scratch for inspection).
> **Result:** Full repository access succeeded — zero missing files.

## 1. Existing Architecture in Reference Repo
- **Frontend (`client/`):** React 18.3, Vite 5.4, React Router 6.26, Tailwind CSS 3.4, Leaflet 1.9.4 + React Leaflet 4.2.1.
- **Backend (`server/`):** Node.js / Express + MongoDB / Mongoose + Multer + Zod + JWT. *(Not reused — Phase 1 replaces this entirely with Java 17+ / Spring Boot 3.x + Maven + MySQL 8.x.)*
- **Vite dev proxy (`client/vite.config.js`):** Dev server on port `5173`, proxying `/api` and `/uploads` to `VITE_PROXY_TARGET` (default `http://localhost:5001` in reference repo; configure to `http://localhost:8080` for Spring Boot in Phase 2).

## 2. Frontend Routes & Access Rules (`client/src/App.jsx`)

| Route | Component | Access | Purpose |
|---|---|---|---|
| `/login` | `AuthPage mode="login"` | Guest only | Email/password login, "Remember me" email cache |
| `/register` | `AuthPage mode="register"` | Guest only | Registration (reference supports `citizen` / `official` + department) |
| `/forgot-password` | `ForgotPassword` | Guest only | Request password reset email |
| `/reset-password` | `ResetPassword` | Guest only | Complete password reset using `?token=` query param |
| `/reports` | `MyReports` | Citizen | List of authenticated citizen's submitted complaints |
| `/reports/new` | `NewReport` | Citizen | Multipart complaint form with photo/video upload & Leaflet map pin |
| `/reports/:id` | `ReportDetail` | Authenticated | Complaint details, evidence gallery, OSM map, status track, history, staff status panel |
| `/dashboard` | `Dashboard` | Official / Admin | KPI stats bar, status/category filters, paginated queue |
| `*` | `HomeRedirect` | Any | Redirects to `/reports` (citizen), `/dashboard` (staff), or `/login` (guest) |

## 3. UI Components, Context & Libraries (`client/src/`)
- **Components:** `AuthShell.jsx`, `Layout.jsx`, `LocationMap.jsx` (Leaflet + OpenStreetMap, default center `20.5937,78.9629`), `StatusBadge.jsx`, `StatusTrack.jsx`.
- **Context:** `AuthContext.jsx` (stores JWT in `localStorage` under `cc_token`, fetches `/api/auth/me` on mount, clears token on `401`).
- **Libs:** `api.js` (fetch wrapper with `Authorization: Bearer <token>`, `VITE_API_URL`), `meta.js` (caches `/api/meta`, formats dates/timeAgo, `STATUS_STYLE` map).

## 4. API Contract Expectations Found vs. Phase 1 Spring Boot Backend

| Reference Frontend Call (`client/src/lib/api.js`) | Reference Repo Expectation | Phase 1 Spring Boot Equivalent | Adaptation Needed in Phase 2 |
|---|---|---|---|
| `GET /api/meta` | `{ categories, statuses, transitions, departments }` | `GET /api/meta` returns `{ categories, statuses, transitions, departments }` | Update `STATUS_STYLE`, `STEPS`, and label casing to uppercase enums (`ROAD_POTHOLE`..`OTHER`, `SUBMITTED`..`REJECTED`); department uses `id` instead of `_id` |
| `POST /api/auth/register` | `{ name, email, password, role?, department? }` -> `{ token, user }` | `POST /api/auth/register` (`{ name, email, password }`) -> `201 { token, tokenType, expiresInMs, user }` | Public registration always assigns `ROLE_CITIZEN` (least privilege; admins are provisioned via env bootstrap or DB) |
| `POST /api/auth/login` | `{ email, password }` -> `{ token, user }` | `POST /api/auth/login` -> `200 { token, tokenType, expiresInMs, user }` | Read `user.role` as `ROLE_CITIZEN` or `ROLE_ADMIN` |
| `GET /api/auth/me` | `{ user }` | `GET /api/auth/me` -> `200 { user }` (wrapped cleanly) | Same shape (`{ user }`), with `user.id` instead of `user._id` |
| `POST /api/auth/forgot-password` | Sends reset link email | **Deferred / Not implemented in Phase 1** | Do not wire until SMTP/mail provider is configured (no fake email stubs) |
| `POST /api/auth/reset-password` | Resets password via emailed token | **Deferred / Not implemented in Phase 1** | Deferred alongside forgot-password |
| `POST /api/reports` | `multipart/form-data`: `media` (1-4 files), `category`, `title`, `description`, `address`, `lat`, `lng` -> `{ report }` | `POST /api/complaints` `multipart/form-data`: `title`, `description`, `category`, `latitude`, `longitude`, `address`, optional `images` (0-4 image files) | Update endpoint path, field names (`latitude`/`longitude`/`images`), response uses `id` (Long) and `ticketId` |
| `GET /api/reports/mine` | `{ reports }` | `GET /api/complaints/mine` -> paginated or list response | Returns `{ items, page, size, totalElements, totalPages }` (query params `page`, `size`) |
| `GET /api/reports?status=&category=&page=&limit=` | `{ items, total, page, pages }` | `GET /api/complaints?status=&category=&departmentId=&search=&page=&size=` (`ROLE_ADMIN`) | Use `size` (default `20`), `page` (0-indexed Spring convention), read `totalElements`/`totalPages` |
| `GET /api/reports/stats` | `{ total, byStatus, byCategory, avgResolutionHours }` | `GET /api/complaints/stats` (`ROLE_ADMIN`) | Same semantic payload (`total`, `byStatus`, `byCategory`, `avgResolutionHours`) |
| `GET /api/reports/:id` | `{ report }` with `location.coordinates: [lng, lat]`, `media`, `statusHistory` | `GET /api/complaints/{id}` -> detailed DTO with `latitude`, `longitude`, `address`, `images`, `statusHistory` | Replace `location.coordinates` destructuring with `latitude` & `longitude`; map `history` timestamps (`createdAt`) and `changedBy` |
| `PATCH /api/reports/:id/status` | `{ status, note }` -> `{ report }` | `PATCH /api/complaints/{id}/status` (`ROLE_ADMIN`) | Same body `{ status, note }`; returns updated complaint detail DTO |
| `GET /uploads/:filename` | Static uploaded files | `GET /api/uploads/{filename}` (safe path-traversal-guarded serving) | Update `mediaUrl` helper to use backend-returned `url` directly |

## 5. Key Domain Differences (Explicitly Aligned to Phase 1 Spec)
1. **Roles:** Reference repo has `citizen`, `official`, `admin`; Phase 1 implements **`ROLE_CITIZEN`** and **`ROLE_ADMIN`** (with optional `department` FK on `User` for future department-scoped admins).
2. **Categories:** Reference repo has 6 lowercase IDs; Phase 1 implements **`ROAD_POTHOLE`, `GARBAGE`, `WATER_SUPPLY`, `DRAINAGE`, `STREETLIGHTS`, `SANITATION`, `OTHER`**.
3. **Statuses:** Reference repo uses `assigned`; Phase 1 implements **`SUBMITTED`, `UNDER_REVIEW`, `IN_PROGRESS`, `RESOLVED`, `REJECTED`**.
4. **Media:** Reference repo accepts images + videos up to 20 MB each; Phase 1 strictly validates **image uploads** (`image/jpeg`, `image/png`, `image/webp`) with magic-byte verification, UUID filenames, path-traversal protection, and configurable size limits.
5. **Errors:** Reference client reads `data.error`; Phase 1 `@ControllerAdvice` returns a structured JSON error payload containing `timestamp`, `status`, `error`, `message`, `path`, and optional `fieldErrors` (Phase 2 `api.js` should read `data.message || data.error`).
