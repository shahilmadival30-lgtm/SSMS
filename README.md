# Smart Student Management System (SSMS)

A complete, production-ready, multi-tenant **Smart Student Management System** built from scratch with **React 18, TypeScript, Vite, Tailwind CSS, Recharts, Java 21, Spring Boot 3.4, Spring Security, JWT, Flyway, and PostgreSQL 16**.

## Key Capabilities
- **7 Role-Based Portals**: Super Admin, College Administrator, Principal, HOD, Teacher/Faculty, Student, and Parent/Guardian with backend-enforced RBAC and institution/department/owner scoping.
- **Public Website**: Home, About, Features, Modules, Contact (persisted to PostgreSQL), Login, Registration, and Forgot Password.
- **Complete Academic ERP**:
  - Multi-institution governance, user/role/permission management, and immutable audit logs.
  - Student lifecycle (auto Student ID & Admission No, multi-filter search, profile view, photo upload, bulk Excel import/export, archive).
  - Faculty profiles, qualifications, workload, subject assignment, and faculty attendance.
  - Departments, courses, auto-generated semesters, subjects, sections, classrooms, and configurable grading rules.
  - Subject-wise & daily attendance with duplicate prevention, audit trails, and `<75%` low-attendance alerts.
  - Examinations, max-marks validation, automatic grade/percentage/SGPA/CGPA computation, result publishing, and downloadable **PDF marksheets**.
  - Weekly timetables with server-side **teacher, classroom, and section conflict detection**.
  - Fee structures, scholarships/concessions, student fee ledgers, verified payment recording, and **PDF receipts**.
  - Assignments, file attachments, student submissions (with late tracking), grading/feedback, and study materials library.
  - Announcements, notifications (with preferences), direct authorized messaging, and academic calendar.
  - Role-specific live dashboards with Recharts analytics and live **PDF & Excel reporting**.
  - Light, Dark, and System theme persistence across the entire responsive SaaS UI.

## Quick Start (Docker Compose)
```bash
cp .env.example .env
# Edit .env and set strong POSTGRES_PASSWORD and JWT_SECRET
docker compose up --build -d
```
- **Frontend**: http://localhost
- **Backend API**: http://localhost:8080/api/v1
- **Swagger / OpenAPI**: http://localhost:8080/swagger-ui.html
- **Health Check**: http://localhost:8080/actuator/health

## Local Development Setup
### 1. Start PostgreSQL 16
```bash
docker run -d --name ssms-postgres \
  -e POSTGRES_DB=smart_student_management \
  -e POSTGRES_USER=ssms_user \
  -e POSTGRES_PASSWORD=ssms_local_dev_password \
  -p 5432:5432 postgres:16-alpine
```

### 2. Run Backend (Java 21 + Maven)
```bash
cd backend
mvn spring-boot:run
```
Flyway automatically applies `V1__init_schema.sql` and `V2__seed_roles_permissions.sql`, and `DemoDataSeeder` initializes one complete institutional workspace (`St. Aurelia Institute of Technology`) when the database is empty.

### 3. Run Frontend (Node 22 + Vite)
```bash
cd frontend
npm install
npm run dev
```
Open http://localhost:5173

## Seeded Local Demo Accounts
| Role | Email | Password |
|---|---|---|
| Super Admin | `superadmin@ssms.edu` | `SuperAdmin@123` |
| College Admin | `admin@sait.edu` | `Admin@123` |
| Principal | `principal@sait.edu` | `Principal@123` |
| HOD (CSE) | `hod.cse@sait.edu` | `Hod@12345` |
| Teacher | `teacher@sait.edu` | `Teacher@123` |
| Student | `student@sait.edu` | `Student@123` |
| Parent | `parent@sait.edu` | `Parent@123` |

## Testing
```bash
# Backend unit tests
cd backend && mvn test

# Frontend unit tests & production build
cd frontend && npm test && npm run build
```

## Documentation Index
- [PROJECT_DOCUMENTATION.md](./PROJECT_DOCUMENTATION.md) — Complete product blueprint & roadmap
- [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md) — 35 core + 8 supporting PostgreSQL tables
- [API_DOCUMENTATION.md](./API_DOCUMENTATION.md) — REST API endpoints & Swagger
- [ARCHITECTURE.md](./ARCHITECTURE.md) — System, frontend & backend architecture
- [UI_UX_GUIDELINES.md](./UI_UX_GUIDELINES.md) — Design tokens, typography & components
- [SECURITY.md](./SECURITY.md) — Auth, RBAC, rate limiting & upload security
- [TESTING.md](./TESTING.md) — Actual test execution & E2E results
- [DEPLOYMENT.md](./DEPLOYMENT.md) — Docker, production env & backup strategy
- [DEVELOPMENT_PROGRESS.md](./DEVELOPMENT_PROGRESS.md) — Phase-by-phase tracker
