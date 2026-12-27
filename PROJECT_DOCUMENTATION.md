# Smart Student Management System (SSMS) — Product Blueprint & Documentation

## 1. Project Objectives
Build a multi-tenant, enterprise-grade, commercial SaaS educational institution management platform from scratch. SSMS unifies student lifecycle management, faculty operations, academic structure, attendance tracking, examinations & SGPA/CGPA grading, conflict-free timetabling, fee & scholarship accounting, coursework & study materials, communication, notifications, analytics, and audit governance into a single secure web application.

## 2. Target Users
- University & college groups operating one or multiple institutions.
- Academic leadership (Principals, Deans, Heads of Department).
- Teaching faculty and lab instructors.
- Enrolled undergraduate, postgraduate, and diploma students.
- Parents and legal guardians monitoring student progress.
- Platform operators and IT administrators.

## 3. User Roles & Scope Matrix
| Role | Code | Data Scope | Primary Responsibilities |
|---|---|---|---|
| Super Admin | `SUPER_ADMIN` | Platform-wide (all institutions) | Register institutions, manage college admins, roles, permissions, system settings, global audit logs, platform analytics |
| College Administrator | `ADMIN` | Single institution | Admissions, faculty records, departments, courses, fee structures, payments, timetables, scholarships, institutional reports |
| Principal | `PRINCIPAL` | Single institution | Read-heavy executive oversight: department performance, faculty & attendance analytics, exam results, announcements |
| Head of Department | `HOD` | Assigned department | Department students/faculty, subject allocations, attendance monitoring, exam oversight, department announcements |
| Teacher / Faculty | `TEACHER` | Assigned subjects & sections | Attendance marking, marks entry, assignments, evaluation, study materials, timetable view, parent/student messaging |
| Student | `STUDENT` | Own record only | Profile, attendance, timetable, exam schedule, marksheets/SGPA/CGPA, assignments, study materials, fee ledger |
| Parent / Guardian | `PARENT` | Linked children only | Child attendance, academic results, fee dues & receipts, announcements, messaging faculty |

## 4. Functional Requirements (18 Independent Modules)
1. **Identity & Access Control**: Registration, login, logout, token refresh, forgot/reset/change password, account activation/suspension, profile updates, RBAC + fine-grained permissions.
2. **Multi-Institution Governance (Super Admin)**: Institution CRUD, college admin provisioning, role/permission management, audit logs, platform analytics.
3. **Academic Structure**: Academic years, departments, HOD assignment, courses, semesters, subjects (code, credits, type), sections, classrooms.
4. **Student Lifecycle Management**: Admissions, auto-generated Student ID & Admission No, personal/guardian/address/academic records, document/photo uploads, status lifecycle, archive/soft-delete, advanced search & filters, bulk Excel import/export.
5. **Faculty Management**: Auto-generated Faculty ID, qualifications, experience, department & subject assignments, faculty attendance, timetable, workload tracking.
6. **Parent Linking**: Parent accounts linked to one or more students (`student_parents`) with relationship metadata and strict isolation.
7. **Enrollment Management**: Student enrollments per academic year, course, semester, and section.
8. **Attendance Management**: Daily, subject-wise, and class-wise student attendance + faculty attendance, duplicate prevention, calendar view, percentage calculation, low-attendance alerts (<75%), monthly/semester reports, audit trail on edits.
9. **Examinations & Grading**: Internal, semester, and practical exams; subject exam schedules; marks entry with max-marks validation; assignment marks; configurable institutional grading rules; automatic percentage, grade, SGPA, and CGPA calculation; result publishing; marksheets & history.
10. **Timetable Management**: Weekly class, faculty, and room timetables; publishing workflow; server-side conflict detection preventing teacher, classroom, and section overlaps.
11. **Fees & Scholarships**: Course/semester fee structures (tuition, exam, lab, other); student fee ledger; scholarship/concession application; server-verified payment recording (manual/offline or gateway-verified); pending balance tracking; printable receipts; fee reports.
12. **Assignments & Study Materials**: Assignment CRUD with deadlines & attachments, student submissions & late tracking, teacher grading/feedback; PDF/document study material repository scoped by subject/semester with access controls.
13. **Communication & Notifications**: Notification center (read/unread, preferences, history), targeted announcements (college, department, faculty, role), direct authorized messaging, academic calendar events.
14. **Role-Specific Dashboards**: Tailored KPIs and charts backed exclusively by live PostgreSQL aggregates for all 7 roles.
15. **Reporting & Analytics**: Student, faculty, attendance, examination, department, performance, fee, and assignment reports with multi-criteria filtering, sorting, PDF export, and Excel export.
16. **Public Marketing Site**: Home, About Us, Features, Modules, Contact, Login, Registration (no fabricated statistics or testimonials).
17. **File Management**: Validated, size-limited, UUID-named local/object file storage with MIME/extension allowlists and path-traversal protection.
18. **Audit & Compliance**: Immutable `audit_logs` capturing actor, institution, entity, action, timestamp, and metadata for sensitive mutations (attendance edits, marks updates, fee payments, user/role changes).

## 5. Non-Functional Requirements
- **Security**: BCrypt hashing (strength 10–12), HMAC-SHA256 JWT access & refresh tokens, Spring Security stateless filter chain, method-level `@PreAuthorize` + service-level resource scoping, Bean Validation, parameterized JPA queries, strict CORS, security headers, rate limiting, safe file uploads.
- **Performance**: Indexed foreign keys and composite search columns, server-side pagination/sorting, aggregate SQL queries for dashboards, Vite code splitting, lazy routes.
- **Reliability & Integrity**: ACID transactions, Flyway versioned migrations, unique constraints preventing duplicate attendance/enrollments/timetable conflicts, soft deletes for core records.
- **Accessibility & Responsiveness**: Semantic HTML, keyboard focus indicators, ARIA labels, WCAG AA contrast in both Light and Dark modes, responsive from 360px mobile to wide desktop.
- **Maintainability**: Clean layered backend (`controller → service → repository → entity/dto`), modular React feature structure, shared UI component library, OpenAPI/Swagger documentation.

## 6. System Architecture
```
[ Browser / Mobile ]
        │ HTTPS (REST/JSON + Multipart)
        ▼
[ Nginx / Vite SPA (React 18 + TS + Tailwind + Recharts) ]
        │ /api/v1/*
        ▼
[ Spring Boot 3.4 REST API (Java 21) ]
  ├── SecurityFilterChain (CORS, Security Headers, Rate Limit, JWT Filter)
  ├── Controllers (OpenAPI annotated, Bean Validation)
  ├── Services (Transactional business logic, RBAC scoping, Audit logging)
  ├── Document Engine (Apache POI Excel, OpenPDF PDF)
  └── Repositories (Spring Data JPA / Hibernate)
        │ JDBC
        ▼
[ PostgreSQL 16 (smart_student_management) + Flyway ]
```

## 7. Database Architecture
35 normalized relational tables in `smart_student_management`, managed by Flyway:
`institutions`, `users`, `roles`, `permissions`, `user_roles`, `departments`, `students`, `parents`, `student_parents`, `faculty`, `courses`, `semesters`, `subjects`, `sections`, `academic_years`, `enrollments`, `attendance`, `examinations`, `exam_subjects`, `marks`, `results`, `classrooms`, `timetables`, `fee_structures`, `student_fees`, `payments`, `scholarships`, `assignments`, `submissions`, `study_materials`, `announcements`, `notifications`, `messages`, `academic_calendar`, `audit_logs` (plus `role_permissions`, `faculty_subjects`, `faculty_attendance`, `grading_rules`, `password_reset_tokens`, `refresh_tokens`, `notification_preferences`, and `contact_inquiries` supporting full feature integrity).

## 8. API Architecture
- Base path: `/api/v1`
- Standardized JSON envelope: `{ success, message, data, timestamp }` and paginated payload `{ content, page, size, totalElements, totalPages, last }`.
- Proper HTTP status codes: `200`, `201`, `204`, `400`, `401`, `403`, `404`, `409`, `422`, `429`, `500`.
- Interactive OpenAPI 3 / Swagger UI at `/swagger-ui.html`.

## 9. Frontend Architecture
- `src/api/`: Axios client with JWT injection, refresh handling, centralized error normalization.
- `src/context/`: AuthContext (session, role, permissions) and ThemeContext (light/dark/system).
- `src/components/ui/`: Reusable enterprise SaaS design system primitives (Button, Input, Select, Modal, ConfirmDialog, DataTable, Tabs, Badge, Card, Pagination, Breadcrumbs, Toast, Skeleton, EmptyState, ErrorState, FileUploader, Tooltip).
- `src/components/layout/`: PublicLayout and AppLayout (collapsible role-aware sidebar, top bar, global search, notification drawer, profile menu, mobile drawer).
- `src/pages/`: Public marketing pages, auth pages, 7 role-aware dashboards, and full CRUD pages for every module.

## 10. UI/UX Design Strategy
- Primary: Deep Navy (`#1E3A5F` / `#243B6B`), Secondary: Slate Blue (`#3B6EA5`), Accent: Restrained Teal (`#0F766E`).
- Light surfaces: `#F6F7F9` canvas, `#FFFFFF` cards, `#E2E8F0` borders.
- Dark surfaces: `#0B1120` canvas, `#111827` / `#1E293B` cards, `#334155` borders.
- Typography: `Inter` with `tabular-nums` for financial, attendance, and grading data.

## 11. Security Architecture
- Stateless JWT auth + secure refresh tokens stored hashed in PostgreSQL.
- BCrypt password hashing (never returned in DTOs).
- Role-based + institution/department/owner-scoped authorization checks in services.
- In-memory sliding-window rate limiter on auth endpoints.
- Strict file upload allowlist (PDF, PNG, JPG, JPEG, DOCX, XLSX, CSV, PPTX, TXT), size limit, safe generated filenames, canonical path check.
- Global exception handler suppressing internal stack traces.

## 12. Testing Strategy
- Backend: JUnit 5 + Mockito unit tests (grade/SGPA/CGPA calculations, timetable conflict detection, fee balance, JWT/security) + Spring Boot MockMvc integration tests against PostgreSQL.
- Frontend: TypeScript strict type checking, Vite production build, Vitest unit/component tests, and real browser verification across desktop & mobile, light & dark modes.
- E2E workflow script verifying all 17 end-to-end scenarios (institution creation → admin → departments → courses → students → faculty → subjects → attendance → exams → marks → results → reports → assignments → submissions → parent access → student access → unauthorized block).

## 13. Deployment Strategy
- Multi-stage Dockerfiles for backend (Maven build → Eclipse Temurin 21 JRE Alpine) and frontend (Node 22 build → Nginx Alpine with `/api` proxy & SPA fallback).
- Production `docker-compose.yml` orchestrating PostgreSQL 16 (with health check & persistent volume), Spring Boot API, and Nginx frontend.
- Backup/restore helper scripts under `scripts/`.

## 14. Development Roadmap & Module Dependency Order
1. Workspace, env, PostgreSQL container, `.gitignore`, documentation baseline.
2. Flyway schema migrations (V1 schema + V2 seed permissions/roles/demo institutional dataset).
3. Spring Boot core: config, security/JWT, rate limiting, exception handling, audit helper, file storage.
4. Core domain entities, repositories, DTOs, and services (Auth/Users → Institutions/Super Admin → Academic Structure → Faculty/Students/Parents → Attendance → Exams/Results → Timetable → Fees/Scholarships → Assignments/Materials → Notifications/Announcements/Messages/Calendar → Dashboards/Reports).
5. Frontend foundation: Vite + TS + Tailwind design tokens, theme/auth context, reusable UI library, layouts, brand logo.
6. Public website pages + Auth flows.
7. Role-specific dashboards + all authenticated management modules wired to live APIs.
8. Testing (JUnit, Mockito, Vitest, full 17-step E2E API verification, browser UI checks).
9. Performance tuning, Docker Compose build/verification, and complete documentation suite.
