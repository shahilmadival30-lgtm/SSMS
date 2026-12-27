# Security & Privacy Architecture

## Authentication & Session Security
- Passwords hashed with **BCrypt** (cost factor 10); password hashes are never returned in API responses.
- **Stateless JWT access tokens** signed with HMAC-SHA256 (`JWT_SECRET` supplied via environment variable in production).
- **Rotating opaque refresh tokens** persisted as SHA-256 hashes in PostgreSQL (`refresh_tokens`).
- **One-time password reset tokens** stored hashed with 1-hour expiry.

## Authorization & Data Isolation
- Spring Security `@EnableMethodSecurity` with `@PreAuthorize` role enforcement on all protected mutations and admin reads.
- Service-layer resource scoping (`SecurityUtils.requireInstitutionId(...)`):
  - `SUPER_ADMIN`: Platform-wide governance.
  - `ADMIN` / `PRINCIPAL` / `HOD` / `TEACHER`: Scoped strictly to their institution (cross-tenant access returns `403`).
  - `STUDENT`: Restricted to own attendance, results, marksheets, fees, and profile (`403` on others).
  - `PARENT`: Restricted strictly to students linked in `student_parents` (`403` on unlinked students).
- Public self-registration only permits `STUDENT` or `PARENT` roles (never privileged roles).

## Transport, Input & Upload Hardening
- Parameterized JPQL/JPA queries prevent SQL injection.
- Jakarta Bean Validation on request DTOs; `GlobalExceptionHandler` suppresses stack traces.
- Security response headers (`X-Frame-Options: SAMEORIGIN`, `X-Content-Type-Options: nosniff`, XSS protection header).
- Sliding-window rate limiting on `/api/v1/auth/login`, `/register`, and `/forgot-password` (`429 Too Many Requests`).
- File upload hardening: 10 MB size cap, strict extension allowlist (`pdf`, `png`, `jpg`, `jpeg`, `webp`, `doc`, `docx`, `xls`, `xlsx`, `csv`, `ppt`, `pptx`, `txt`), UUID-generated filenames, and canonical path-traversal validation.
- Secrets excluded via `.gitignore`; production profile (`application-prod.yml`) requires explicit environment variables.
- Payments: Online gateway payments are explicitly blocked unless a legitimate provider with server-side webhook verification is configured; fabricated payment success is prevented.
