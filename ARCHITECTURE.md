# System Architecture

## High-Level Architecture
```
Client Browser (Desktop / Tablet / Mobile)
   │
   ▼
Nginx (SPA Fallback + Gzip + Security Headers + /api Proxy)
   │
   ▼
Spring Boot 3.4 REST API (Java 21)
   ├── RateLimitingFilter (sliding-window auth throttling)
   ├── JwtAuthenticationFilter (HMAC-SHA256 stateless auth)
   ├── Controllers (validation, OpenAPI, @PreAuthorize)
   ├── Services (AuditService, GradingService, FileStorageService, ReportExportService, NotificationService)
   └── Repositories (Spring Data JPA / Hibernate 6.6)
   │
   ▼
PostgreSQL 16 (smart_student_management) + Flyway Migrations
```

## Backend Layering (`com.ssms`)
- `common/`: `ApiResponse`, `PageResponse`, `AppException`, `GlobalExceptionHandler`
- `config/`: `SecurityConfig`, `OpenApiConfig`, `DemoDataSeeder`
- `security/`: `CustomUserDetails`, `CustomUserDetailsService`, `JwtService`, `JwtAuthenticationFilter`, `RateLimitingFilter`, `SecurityUtils`
- `entity/`: Normalized JPA entities validated against Flyway SQL on boot (`ddl-auto: validate`)
- `repository/`: Spring Data JPA repositories with parameterized JPQL queries
- `service/`: Reusable domain logic (`GradingService`, `ReportExportService`, `FileStorageService`, `AuditService`, `NotificationService`)
- `controller/`: Modular REST controllers per business domain

## Frontend Layering (`frontend/src`)
- `api/client.ts`: Axios instance with Bearer injection, silent refresh-token rotation queue, error normalization, and authenticated blob downloads
- `context/`: `ThemeContext` (light/dark/system), `AuthContext` (session/role/permissions), `ToastContext`
- `components/ui/`: Shared SaaS component library
- `components/layout/`: `PublicLayout` and `AppLayout` (collapsible role-aware sidebar, breadcrumbs, global search, notification bell, profile dropdown, mobile drawer)
- `pages/`: Feature-grouped views (`public`, `auth`, `dashboard`, `students`, `faculty`, `academics`, `attendance`, `exams`, `timetable`, `fees`, `coursework`, `communication`, `reports`, `admin`, `settings`)
