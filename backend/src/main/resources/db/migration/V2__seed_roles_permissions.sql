-- ============================================================================
-- Smart Student Management System (SSMS) — Flyway Migration V2
-- Seed System Roles, Permissions, and Role-Permission Mappings
-- ============================================================================

INSERT INTO roles (name, display_name, description, is_system) VALUES
    ('SUPER_ADMIN', 'Super Admin', 'Platform-wide governance across all institutions', TRUE),
    ('ADMIN', 'College Administrator', 'Full operational management for an institution', TRUE),
    ('PRINCIPAL', 'Principal', 'Executive academic oversight across the institution', TRUE),
    ('HOD', 'Head of Department', 'Department-level academic and operational management', TRUE),
    ('TEACHER', 'Teacher / Faculty', 'Teaching, attendance, marks, assignments, and materials', TRUE),
    ('STUDENT', 'Student', 'Personal academics, attendance, results, assignments, and fees', TRUE),
    ('PARENT', 'Parent / Guardian', 'Read-only access to linked students progress and dues', TRUE)
ON CONFLICT (name) DO NOTHING;

INSERT INTO permissions (code, module, description) VALUES
    ('INSTITUTIONS_MANAGE', 'INSTITUTIONS', 'Create, update, suspend institutions'),
    ('USERS_MANAGE', 'USERS', 'Create, edit, activate, suspend users'),
    ('ROLES_MANAGE', 'ROLES', 'Manage roles and permissions'),
    ('AUDIT_VIEW', 'AUDIT', 'View audit trail logs'),
    ('DEPARTMENTS_MANAGE', 'ACADEMICS', 'Manage departments and HOD assignments'),
    ('COURSES_MANAGE', 'ACADEMICS', 'Manage courses, semesters, subjects, sections'),
    ('ACADEMICS_VIEW', 'ACADEMICS', 'View academic structure'),
    ('STUDENTS_MANAGE', 'STUDENTS', 'Admit, edit, archive, import/export students'),
    ('STUDENTS_VIEW', 'STUDENTS', 'View authorized student records'),
    ('FACULTY_MANAGE', 'FACULTY', 'Manage faculty records and subject allocations'),
    ('FACULTY_VIEW', 'FACULTY', 'View faculty records'),
    ('ATTENDANCE_MARK', 'ATTENDANCE', 'Mark and edit attendance'),
    ('ATTENDANCE_VIEW', 'ATTENDANCE', 'View attendance records and reports'),
    ('EXAMS_MANAGE', 'EXAMS', 'Create exams, schedule subjects, publish results'),
    ('MARKS_ENTER', 'EXAMS', 'Enter and edit marks for assigned subjects'),
    ('RESULTS_VIEW', 'EXAMS', 'View published results and marksheets'),
    ('TIMETABLE_MANAGE', 'TIMETABLE', 'Create, update, publish timetables'),
    ('TIMETABLE_VIEW', 'TIMETABLE', 'View timetables'),
    ('FEES_MANAGE', 'FEES', 'Manage fee structures, concessions, payments'),
    ('FEES_VIEW', 'FEES', 'View authorized fee ledgers and receipts'),
    ('ASSIGNMENTS_MANAGE', 'COURSEWORK', 'Create and grade assignments, upload materials'),
    ('ASSIGNMENTS_SUBMIT', 'COURSEWORK', 'Submit assignments and download materials'),
    ('ANNOUNCEMENTS_MANAGE', 'COMMUNICATION', 'Create and manage announcements'),
    ('REPORTS_EXPORT', 'REPORTS', 'Generate and export PDF/Excel reports')
ON CONFLICT (code) DO NOTHING;

-- SUPER_ADMIN gets all permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'SUPER_ADMIN'
ON CONFLICT DO NOTHING;

-- ADMIN gets all institution-level permissions (except INSTITUTIONS_MANAGE, ROLES_MANAGE)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code NOT IN ('INSTITUTIONS_MANAGE', 'ROLES_MANAGE')
WHERE r.name = 'ADMIN'
ON CONFLICT DO NOTHING;

-- PRINCIPAL
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('AUDIT_VIEW','ACADEMICS_VIEW','STUDENTS_VIEW','FACULTY_VIEW','ATTENDANCE_VIEW','RESULTS_VIEW','TIMETABLE_VIEW','FEES_VIEW','ANNOUNCEMENTS_MANAGE','REPORTS_EXPORT')
WHERE r.name = 'PRINCIPAL'
ON CONFLICT DO NOTHING;

-- HOD
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('ACADEMICS_VIEW','STUDENTS_VIEW','FACULTY_VIEW','ATTENDANCE_MARK','ATTENDANCE_VIEW','MARKS_ENTER','RESULTS_VIEW','TIMETABLE_MANAGE','TIMETABLE_VIEW','ASSIGNMENTS_MANAGE','ANNOUNCEMENTS_MANAGE','REPORTS_EXPORT')
WHERE r.name = 'HOD'
ON CONFLICT DO NOTHING;

-- TEACHER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('ACADEMICS_VIEW','STUDENTS_VIEW','ATTENDANCE_MARK','ATTENDANCE_VIEW','MARKS_ENTER','RESULTS_VIEW','TIMETABLE_VIEW','ASSIGNMENTS_MANAGE','REPORTS_EXPORT')
WHERE r.name = 'TEACHER'
ON CONFLICT DO NOTHING;

-- STUDENT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('ACADEMICS_VIEW','ATTENDANCE_VIEW','RESULTS_VIEW','TIMETABLE_VIEW','FEES_VIEW','ASSIGNMENTS_SUBMIT')
WHERE r.name = 'STUDENT'
ON CONFLICT DO NOTHING;

-- PARENT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
  ON p.code IN ('ACADEMICS_VIEW','ATTENDANCE_VIEW','RESULTS_VIEW','TIMETABLE_VIEW','FEES_VIEW')
WHERE r.name = 'PARENT'
ON CONFLICT DO NOTHING;
