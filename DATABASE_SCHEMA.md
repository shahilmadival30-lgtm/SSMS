# Database Schema Documentation

**Database:** `smart_student_management` (PostgreSQL 16)
**Migration Tool:** Flyway (`backend/src/main/resources/db/migration/`)
- `V1__init_schema.sql`: Complete normalized relational schema (35 core tables + 8 supporting tables)
- `V2__seed_roles_permissions.sql`: Immutable system roles (`7`), granular permissions (`24`), and role-permission mappings

## Core Tables (35)
1. `institutions` — Multi-tenant institution profiles with status & soft delete
2. `users` — Central user directory with BCrypt `password_hash`, status, soft delete
3. `roles` — 7 system roles (`SUPER_ADMIN`, `ADMIN`, `PRINCIPAL`, `HOD`, `TEACHER`, `STUDENT`, `PARENT`)
4. `permissions` — 24 module-scoped permission codes
5. `user_roles` — Many-to-many user ↔ role assignments
6. `departments` — Academic departments with optional `hod_user_id`
7. `students` — Student lifecycle records with unique `student_code`, `admission_number`, guardian & academic refs
8. `parents` — Parent/guardian profiles
9. `student_parents` — Many-to-many linking students ↔ parents with relationship metadata
10. `faculty` — Faculty profiles with unique `faculty_code`, designation, qualification, experience
11. `courses` — Academic programs linked to departments (`duration_years`, `total_semesters`)
12. `semesters` — Auto-provisioned semesters per course
13. `subjects` — Curriculum subjects with credits, type (`THEORY`/`PRACTICAL`/`ELECTIVE`/`PROJECT`), max marks
14. `sections` — Class sections per course/semester with capacity and advisor
15. `academic_years` — Institutional academic years (`is_current` marker)
16. `enrollments` — Student enrollment per semester/academic year (unique constraint prevents duplicates)
17. `attendance` — Daily/subject-wise student attendance (unique on `student_id, subject_id, attendance_date, session_slot`)
18. `examinations` — Exams (`INTERNAL`/`MIDTERM`/`SEMESTER`/`PRACTICAL`/`SUPPLEMENTARY`)
19. `exam_subjects` — Subject exam schedules with `max_marks` & `passing_marks`
20. `marks` — Internal, external, assignment, total marks, percentage, grade, grade_point (unique per exam/subject/student)
21. `results` — Published semester results with `sgpa`, `cgpa`, earned credits, `PASS`/`FAIL`
22. `classrooms` — Lecture halls, labs, seminar halls, auditoriums
23. `timetables` — Weekly class slots indexed by section, faculty, and classroom for overlap detection
24. `fee_structures` — Course/semester fee plans (tuition, exam, lab, other, total)
25. `student_fees` — Assigned student fee ledgers tracking gross, concession, net, paid, status
26. `payments` — Verified payment records with unique `receipt_number`
27. `scholarships` — Percentage or fixed concession schemes
28. `assignments` — Coursework assignments with due dates & max marks
29. `submissions` — Student submissions with late detection, marks, and feedback
30. `study_materials` — Subject-scoped notes/PDFs/slides repository
31. `announcements` — Targeted campus/department notices
32. `notifications` — Per-user read/unread notification inbox
33. `messages` — Authorized direct user-to-user messaging
34. `academic_calendar` — Holidays, exams, workshops, vacations, deadlines
35. `audit_logs` — Immutable security & academic mutation trail

## Supporting Tables (8)
- `role_permissions` — Role ↔ permission join table
- `refresh_tokens` — SHA-256 hashed rotating refresh tokens
- `password_reset_tokens` — SHA-256 hashed one-time reset tokens
- `faculty_subjects` — Faculty ↔ subject/section teaching allocations
- `faculty_attendance` — Daily staff attendance records
- `grading_rules` — Configurable institution-level grade bands
- `notification_preferences` — Per-user alert opt-in flags
- `contact_inquiries` — Public website contact form submissions

## Integrity Safeguards
- Foreign keys with appropriate `ON DELETE CASCADE` / `RESTRICT` / `SET NULL`.
- `CHECK` constraints for statuses, date ranges (`end_date >= start_date`), positive marks, capacities, and time intervals (`end_time > start_time`).
- `UNIQUE` constraints preventing duplicate attendance entries, duplicate enrollments, duplicate exam marks, and duplicate fee assignments.
- Soft-delete flags (`deleted`) on `institutions`, `users`, `departments`, `courses`, `subjects`, `faculty`, and `students`.
- Hibernate runs with `ddl-auto: validate` so schema drift fails fast on startup.
