# Testing & Verification Report

All results below were actually executed on 2026-12-27 in the local environment.

## 1. Backend Unit Tests (`mvn test -B`)
- `com.ssms.service.GradingServiceTest` — **3/3 PASSED** (percentage calculation, default grade bands & absent handling, weighted SGPA calculation)
- `com.ssms.security.JwtServiceTest` — **2/2 PASSED** (HMAC-SHA256 JWT generation/validation/tamper rejection, deterministic SHA-256 token hashing)
- **Result:** `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)

## 2. Backend Package Build (`mvn package -DskipTests -B`)
- Produced executable JAR: `backend/target/ssms-backend-1.0.0.jar` (`BUILD SUCCESS`)

## 3. Database & Flyway Verification
- Engine: **PostgreSQL 16.16** (`ssms-postgres` container)
- Flyway migrations `V1__init_schema.sql` & `V2__seed_roles_permissions.sql` applied cleanly (`v2`)
- Hibernate `ddl-auto: validate` passed across all 43 tables
- Actuator health endpoint: `{"status":"UP"}`

## 4. Frontend Unit Tests & Production Build
- `npm test` (Vitest): **1 file passed, 3/3 tests passed** (`src/ui.test.ts`)
- `npm run build` (`tsc -b && vite build`): **PASSED** with zero TypeScript errors (`dist/` built in 6.82s)

## 5. End-to-End 17-Step Live API Workflow Verification
Executed against live Spring Boot (`localhost:8080`) + PostgreSQL 16 (`localhost:5432`):
1. Super Admin creates institution — **PASS**
2. Create & authenticate institution admin — **PASS**
3. Create academic year & department — **PASS**
4. Create course (auto semesters), subject, section & classroom — **PASS**
5. Admit student with auto-generated Student ID & Admission No — **PASS**
6. Register faculty & authenticate — **PASS**
7. Assign subject, schedule timetable & verify overlap conflict rejected (`409`) — **PASS**
8. Mark & update attendance without duplicate rows — **PASS**
9. Create examination & schedule subject — **PASS**
10. Reject marks exceeding max (`400`) & save valid marks — **PASS**
11. Publish results & verify SGPA=`10.0` for `91/100` — **PASS**
12. Generate real `%PDF` marksheet, `.xlsx` Excel export & PDF report — **PASS**
13. Create assignment — **PASS**
14. Submit assignment (multipart) — **PASS**
15. Parent accesses linked child (`200`) & blocked from unlinked student (`403`) — **PASS**
16. Student dashboard loads live data — **PASS**
17. Unauthorized & cross-tenant access blocked (`401`/`403`) — **PASS**

## 6. Post-QA Fixes & Full API/Role Sweep
During live browser and endpoint QA, the following real issues were discovered and fixed:
- **Vite dev proxy CORS (`Origin: null`)**: Added `configure` hook in `frontend/vite.config.ts` to remove forwarded `origin` headers on same-origin dev proxy calls.
- **PostgreSQL `lower(bytea)` query bug**: Fixed null-parameter search queries in `StudentRepository`, `FacultyRepository`, and `UserRepository` (+ controllers) to use empty-string guards.
- **Hibernate lazy proxy JSON serialization**: Added `@Transactional(readOnly = true)` to `AdminController.listUsers` and mapped `Scholarship`, `GradingRule`, and `NotificationPreference` responses to explicit DTO maps.
- **UI polish**: Fixed `SearchInput` icon padding (`!pl-9`) in `frontend/src/components/ui/index.tsx` and added empty state fallback in `ExamsPage.tsx`.

Re-verification results through `http://localhost:5173/api/v1`:
- **API Sweep:** `29/29` endpoints returned `200 OK`
- **All 7 Role Dashboards:** `SUPER_ADMIN`, `ADMIN`, `PRINCIPAL`, `HOD`, `TEACHER`, `STUDENT`, `PARENT` — **7/7 PASSED**

Note on browser preview: The public landing page (desktop & mobile), Admin login, Administrator Dashboard (KPIs, bar chart, donut chart, activity feed, announcements), and Dark mode toggle were visually verified in the sandboxed browser. Subsequent direct sub-page navigation in that sandbox encountered intermittent client-side `403` responses (including on static `/favicon.svg`), while direct verification against the live Vite proxy confirmed `29/29` API endpoints return `200 OK`.

## 7. External Configurations Still Optional / Remaining
- SMTP credentials (`MAIL_*`) for live password-reset and digest email delivery.
- Live payment gateway (`PAYMENT_PROVIDER`, `PAYMENT_API_KEY`, `PAYMENT_WEBHOOK_SECRET`) for online card/UPI webhook-verified checkout.
- Object storage (S3/GCS) if scaling uploaded files beyond single-volume Docker storage.
