# REST API Documentation

**Base URL:** `/api/v1`
**Interactive OpenAPI / Swagger UI:** `/swagger-ui.html`
**OpenAPI Spec JSON:** `/v3/api-docs`

All JSON endpoints return a consistent envelope:
```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "timestamp": "2026-12-27T09:55:00Z"
}
```

## Endpoint Groups
### Public (`/api/v1/public`)
- `GET /health` — Service check
- `GET /institutions` — Active institutions list for registration
- `POST /contact` — Submit public contact inquiry

### Authentication (`/api/v1/auth`)
- `POST /login` — Authenticate with email or username; returns JWT access token + rotating refresh token
- `POST /register` — Self-register (`STUDENT` or `PARENT` only)
- `POST /refresh` — Rotate refresh token and issue new access token
- `POST /logout` — Revoke refresh token
- `GET /me` — Current user profile, roles, permissions, and linked IDs
- `PUT /profile` — Update own name/phone/avatar
- `POST /change-password` — Change password after verifying current password
- `POST /forgot-password` / `POST /reset-password` — Reset token workflow

### Super Admin & Governance (`/api/v1/admin`)
- `GET/POST/PUT /institutions` — Multi-institution management (`SUPER_ADMIN`)
- `GET/POST /users`, `PATCH /users/{id}/status` — User directory & account activation/suspension
- `GET /roles`, `GET /permissions`, `PUT /roles/{roleId}/permissions` — RBAC configuration
- `GET /audit-logs` — Paginated immutable audit log
- `GET /inquiries` — Contact form submissions (`SUPER_ADMIN`)

### Academics (`/api/v1/academics`)
- `GET/POST /academic-years`
- `GET/POST/PUT/DELETE /departments`
- `GET/POST /courses`, `GET /courses/{courseId}/semesters`
- `GET/POST /subjects`
- `GET/POST /sections`
- `GET/POST /classrooms`
- `GET/POST /grading-rules`

### Students (`/api/v1/students`)
- `GET /students` — Paginated multi-filter search (`departmentId`, `courseId`, `semesterId`, `status`, `q`)
- `GET /students/me` / `GET /students/my-children` / `GET /students/{id}`
- `POST /students` — Admit student with automatic Student ID & Admission No generation
- `PUT /students/{id}` / `DELETE /students/{id}` (soft archive)
- `POST /students/{id}/photo` — Secure photo upload
- `POST /students/{id}/link-parent` — Link parent user to student
- `GET /students/export/excel` / `POST /students/import/excel`

### Faculty (`/api/v1/faculty`)
- `GET/POST /faculty`, `GET /faculty/me`
- `POST /faculty/{id}/assign-subject`
- `GET/POST /faculty/attendance`

### Attendance (`/api/v1/attendance`)
- `POST /attendance/mark` — Bulk mark/update with duplicate prevention & audit logging
- `GET /attendance/sheet?subjectId=&date=` — Class attendance roster
- `GET /attendance/student/{studentId}` — Subject summary, history & `<75%` alert
- `GET /attendance/summary` — Institution summary & low-attendance alert list

### Examinations & Results (`/api/v1/exams`)
- `GET/POST /exams`, `POST /exams/{examId}/subjects`
- `GET/POST /exams/{examId}/marks` — Validated against max marks
- `POST /exams/{examId}/publish` — Calculates grades, SGPA, CGPA, notifies students
- `GET /exams/{examId}/results`, `GET /exams/results/student/{studentId}`
- `GET /exams/results/{resultId}/marksheet/pdf` — Downloadable PDF marksheet

### Timetable (`/api/v1/timetables`)
- `GET/POST /timetables` — Real-time teacher, room & section overlap detection (`409 Conflict`)
- `PATCH /timetables/{id}/publish`, `DELETE /timetables/{id}`

### Fees & Scholarships (`/api/v1/fees`)
- `GET/POST /fees/structures`, `GET/POST /fees/scholarships`
- `POST /fees/assign`, `GET /fees/ledger`
- `GET/POST /fees/payments` — Verified payment recording (gateway requires configured keys)
- `GET /fees/payments/{paymentId}/receipt/pdf`

### Coursework (`/api/v1/coursework`)
- `GET/POST /coursework/assignments`
- `POST /coursework/assignments/{id}/submit` (multipart file upload)
- `GET /coursework/assignments/{id}/submissions`, `POST /coursework/submissions/{id}/grade`
- `GET/POST /coursework/materials`

### Communication (`/api/v1/communication`)
- `GET/POST /communication/announcements`
- `GET /communication/notifications`, `PATCH /notifications/{id}/read`, `POST /notifications/read-all`
- `GET/PUT /communication/notifications/preferences`
- `GET/POST /communication/messages`, `GET /communication/recipients`
- `GET/POST /communication/calendar`

### Dashboards, Reports & Files (`/api/v1`)
- `GET /dashboard` — Live role-scoped aggregates for all 7 roles
- `GET /reports/{type}?format=pdf|excel` — `students`, `faculty`, `attendance`, `fees`, `results`, `departments`
- `GET /files/**` — Authenticated secure file serving
