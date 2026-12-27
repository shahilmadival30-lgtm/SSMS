-- ============================================================================
-- Smart Student Management System (SSMS) — Flyway Migration V1
-- Complete Normalized PostgreSQL Schema (35 Core Tables + 8 Supporting Tables)
-- ============================================================================

-- 1. institutions
CREATE TABLE institutions (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(32)  NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    short_name      VARCHAR(50),
    email           VARCHAR(150),
    phone           VARCHAR(40),
    website         VARCHAR(200),
    address         TEXT,
    city            VARCHAR(100),
    state           VARCHAR(100),
    country         VARCHAR(100) DEFAULT 'India',
    postal_code     VARCHAR(20),
    logo_url        VARCHAR(500),
    established_year INT,
    accreditation   VARCHAR(100),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE','SUSPENDED')),
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. users
CREATE TABLE users (
    id                  BIGSERIAL PRIMARY KEY,
    institution_id      BIGINT REFERENCES institutions(id) ON DELETE SET NULL,
    username            VARCHAR(80)  NOT NULL UNIQUE,
    email               VARCHAR(150) NOT NULL UNIQUE,
    password_hash       VARCHAR(255) NOT NULL,
    first_name          VARCHAR(100) NOT NULL,
    last_name           VARCHAR(100) NOT NULL,
    phone               VARCHAR(40),
    avatar_url          VARCHAR(500),
    status              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE','SUSPENDED','PENDING')),
    last_login_at       TIMESTAMPTZ,
    password_changed_at TIMESTAMPTZ,
    deleted             BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_users_institution ON users(institution_id);
CREATE INDEX idx_users_status ON users(status);

-- 3. roles
CREATE TABLE roles (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    display_name VARCHAR(100) NOT NULL,
    description TEXT,
    is_system   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 4. permissions
CREATE TABLE permissions (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(100) NOT NULL UNIQUE,
    module      VARCHAR(60)  NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 5. user_roles
CREATE TABLE user_roles (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id     BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, role_id)
);
CREATE INDEX idx_user_roles_user ON user_roles(user_id);

-- supporting: role_permissions
CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- supporting: refresh_tokens
CREATE TABLE refresh_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);

-- supporting: password_reset_tokens
CREATE TABLE password_reset_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    used        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 6. departments
CREATE TABLE departments (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    code            VARCHAR(32)  NOT NULL,
    name            VARCHAR(150) NOT NULL,
    description     TEXT,
    hod_user_id     BIGINT REFERENCES users(id) ON DELETE SET NULL,
    building        VARCHAR(100),
    email           VARCHAR(150),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE')),
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (institution_id, code)
);
CREATE INDEX idx_departments_inst ON departments(institution_id);

-- 15. academic_years (created early for FK references)
CREATE TABLE academic_years (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT      NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    name            VARCHAR(40) NOT NULL,
    start_date      DATE        NOT NULL,
    end_date        DATE        NOT NULL,
    is_current      BOOLEAN     NOT NULL DEFAULT FALSE,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','CLOSED','UPCOMING')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (institution_id, name),
    CHECK (end_date > start_date)
);

-- 11. courses
CREATE TABLE courses (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    department_id   BIGINT       NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    code            VARCHAR(32)  NOT NULL,
    name            VARCHAR(160) NOT NULL,
    degree_type     VARCHAR(40)  NOT NULL DEFAULT 'UNDERGRADUATE',
    duration_years  INT          NOT NULL DEFAULT 4 CHECK (duration_years BETWEEN 1 AND 8),
    total_semesters INT          NOT NULL DEFAULT 8 CHECK (total_semesters BETWEEN 1 AND 16),
    description     TEXT,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE')),
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (institution_id, code)
);
CREATE INDEX idx_courses_dept ON courses(department_id);

-- 12. semesters
CREATE TABLE semesters (
    id              BIGSERIAL PRIMARY KEY,
    course_id       BIGINT      NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    semester_number INT         NOT NULL CHECK (semester_number BETWEEN 1 AND 16),
    name            VARCHAR(80) NOT NULL,
    academic_year_id BIGINT REFERENCES academic_years(id) ON DELETE SET NULL,
    start_date      DATE,
    end_date        DATE,
    is_active       BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (course_id, semester_number)
);

-- 13. subjects
CREATE TABLE subjects (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    department_id   BIGINT       NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    course_id       BIGINT       NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    semester_id     BIGINT       NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    code            VARCHAR(32)  NOT NULL,
    name            VARCHAR(160) NOT NULL,
    credits         NUMERIC(4,1) NOT NULL DEFAULT 3.0 CHECK (credits >= 0 AND credits <= 20),
    subject_type    VARCHAR(20)  NOT NULL DEFAULT 'THEORY' CHECK (subject_type IN ('THEORY','PRACTICAL','ELECTIVE','PROJECT')),
    max_internal_marks INT       NOT NULL DEFAULT 40,
    max_external_marks INT       NOT NULL DEFAULT 60,
    description     TEXT,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE')),
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (institution_id, code)
);
CREATE INDEX idx_subjects_course_sem ON subjects(course_id, semester_id);

-- 14. sections
CREATE TABLE sections (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT      NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    course_id       BIGINT      NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    semester_id     BIGINT      NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    name            VARCHAR(30) NOT NULL,
    capacity        INT         NOT NULL DEFAULT 60 CHECK (capacity > 0),
    class_advisor_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (course_id, semester_id, name)
);

-- 10. faculty
CREATE TABLE faculty (
    id               BIGSERIAL PRIMARY KEY,
    institution_id   BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    user_id          BIGINT       NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    department_id    BIGINT       NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    faculty_code     VARCHAR(40)  NOT NULL UNIQUE,
    designation      VARCHAR(100) NOT NULL DEFAULT 'Assistant Professor',
    qualification    VARCHAR(150),
    specialization   VARCHAR(150),
    experience_years INT          DEFAULT 0 CHECK (experience_years >= 0),
    date_of_joining  DATE,
    date_of_birth    DATE,
    gender           VARCHAR(20),
    blood_group      VARCHAR(10),
    address          TEXT,
    city             VARCHAR(100),
    state            VARCHAR(100),
    emergency_contact VARCHAR(40),
    employment_type  VARCHAR(30)  DEFAULT 'FULL_TIME',
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','ON_LEAVE','RESIGNED','RETIRED','INACTIVE')),
    deleted          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_faculty_dept ON faculty(department_id);
CREATE INDEX idx_faculty_inst ON faculty(institution_id);

-- supporting: faculty_subjects
CREATE TABLE faculty_subjects (
    id               BIGSERIAL PRIMARY KEY,
    faculty_id       BIGINT NOT NULL REFERENCES faculty(id) ON DELETE CASCADE,
    subject_id       BIGINT NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    section_id       BIGINT REFERENCES sections(id) ON DELETE SET NULL,
    academic_year_id BIGINT REFERENCES academic_years(id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (faculty_id, subject_id, section_id)
);

-- 7. students
CREATE TABLE students (
    id                 BIGSERIAL PRIMARY KEY,
    institution_id     BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    user_id            BIGINT       NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    department_id      BIGINT       NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    course_id          BIGINT       NOT NULL REFERENCES courses(id) ON DELETE RESTRICT,
    semester_id        BIGINT       REFERENCES semesters(id) ON DELETE SET NULL,
    section_id         BIGINT       REFERENCES sections(id) ON DELETE SET NULL,
    academic_year_id   BIGINT       REFERENCES academic_years(id) ON DELETE SET NULL,
    student_code       VARCHAR(40)  NOT NULL UNIQUE,
    admission_number   VARCHAR(50)  NOT NULL UNIQUE,
    roll_number        VARCHAR(40),
    admission_date     DATE         NOT NULL DEFAULT CURRENT_DATE,
    date_of_birth      DATE,
    gender             VARCHAR(20),
    blood_group        VARCHAR(10),
    nationality        VARCHAR(80)  DEFAULT 'Indian',
    category           VARCHAR(40),
    guardian_name      VARCHAR(150),
    guardian_phone     VARCHAR(40),
    guardian_email     VARCHAR(150),
    guardian_relation  VARCHAR(50),
    address            TEXT,
    city               VARCHAR(100),
    state              VARCHAR(100),
    postal_code        VARCHAR(20),
    photo_url          VARCHAR(500),
    documents_json     TEXT,
    previous_education TEXT,
    status             VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','GRADUATED','SUSPENDED','DROPPED','ALUMNI','ARCHIVED')),
    deleted            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_students_inst ON students(institution_id);
CREATE INDEX idx_students_dept_course ON students(department_id, course_id);
CREATE INDEX idx_students_sem_sec ON students(semester_id, section_id);
CREATE INDEX idx_students_status ON students(status);

-- 8. parents
CREATE TABLE parents (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    user_id         BIGINT       NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    occupation      VARCHAR(120),
    annual_income   NUMERIC(14,2),
    address         TEXT,
    city            VARCHAR(100),
    state           VARCHAR(100),
    alternate_phone VARCHAR(40),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 9. student_parents
CREATE TABLE student_parents (
    id              BIGSERIAL PRIMARY KEY,
    student_id      BIGINT      NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    parent_id       BIGINT      NOT NULL REFERENCES parents(id) ON DELETE CASCADE,
    relationship    VARCHAR(40) NOT NULL DEFAULT 'GUARDIAN',
    is_primary      BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, parent_id)
);
CREATE INDEX idx_student_parents_parent ON student_parents(parent_id);

-- 16. enrollments
CREATE TABLE enrollments (
    id               BIGSERIAL PRIMARY KEY,
    student_id       BIGINT      NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    course_id        BIGINT      NOT NULL REFERENCES courses(id) ON DELETE RESTRICT,
    semester_id      BIGINT      NOT NULL REFERENCES semesters(id) ON DELETE RESTRICT,
    section_id       BIGINT      REFERENCES sections(id) ON DELETE SET NULL,
    academic_year_id BIGINT      NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    enrollment_date  DATE        NOT NULL DEFAULT CURRENT_DATE,
    status           VARCHAR(20) NOT NULL DEFAULT 'ENROLLED' CHECK (status IN ('ENROLLED','PROMOTED','COMPLETED','WITHDRAWN')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, semester_id, academic_year_id)
);

-- 17. attendance (student attendance)
CREATE TABLE attendance (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT      NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    student_id      BIGINT      NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    subject_id      BIGINT      NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    section_id      BIGINT      REFERENCES sections(id) ON DELETE SET NULL,
    faculty_id      BIGINT      REFERENCES faculty(id) ON DELETE SET NULL,
    attendance_date DATE        NOT NULL,
    session_slot    VARCHAR(30) NOT NULL DEFAULT 'SESSION_1',
    status          VARCHAR(15) NOT NULL CHECK (status IN ('PRESENT','ABSENT','LEAVE','LATE')),
    remarks         VARCHAR(255),
    marked_by       BIGINT      REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, subject_id, attendance_date, session_slot)
);
CREATE INDEX idx_attendance_student_date ON attendance(student_id, attendance_date);
CREATE INDEX idx_attendance_subject_date ON attendance(subject_id, attendance_date);

-- supporting: faculty_attendance
CREATE TABLE faculty_attendance (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT      NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    faculty_id      BIGINT      NOT NULL REFERENCES faculty(id) ON DELETE CASCADE,
    attendance_date DATE        NOT NULL,
    status          VARCHAR(15) NOT NULL CHECK (status IN ('PRESENT','ABSENT','LEAVE','HALF_DAY')),
    remarks         VARCHAR(255),
    marked_by       BIGINT      REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (faculty_id, attendance_date)
);

-- supporting: grading_rules
CREATE TABLE grading_rules (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    grade_letter    VARCHAR(5)   NOT NULL,
    min_percentage  NUMERIC(5,2) NOT NULL,
    max_percentage  NUMERIC(5,2) NOT NULL,
    grade_point     NUMERIC(4,2) NOT NULL,
    description     VARCHAR(100),
    is_passing      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (institution_id, grade_letter)
);

-- 18. examinations
CREATE TABLE examinations (
    id               BIGSERIAL PRIMARY KEY,
    institution_id   BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    academic_year_id BIGINT       REFERENCES academic_years(id) ON DELETE SET NULL,
    course_id        BIGINT       REFERENCES courses(id) ON DELETE CASCADE,
    semester_id      BIGINT       REFERENCES semesters(id) ON DELETE CASCADE,
    name             VARCHAR(160) NOT NULL,
    exam_type        VARCHAR(30)  NOT NULL CHECK (exam_type IN ('INTERNAL','MIDTERM','SEMESTER','PRACTICAL','SUPPLEMENTARY')),
    start_date       DATE         NOT NULL,
    end_date         DATE         NOT NULL,
    description      TEXT,
    status           VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('DRAFT','SCHEDULED','ONGOING','COMPLETED','PUBLISHED')),
    published_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CHECK (end_date >= start_date)
);
CREATE INDEX idx_exams_inst_status ON examinations(institution_id, status);

-- 19. exam_subjects
CREATE TABLE exam_subjects (
    id              BIGSERIAL PRIMARY KEY,
    examination_id  BIGINT       NOT NULL REFERENCES examinations(id) ON DELETE CASCADE,
    subject_id      BIGINT       NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    exam_date       DATE         NOT NULL,
    start_time      TIME,
    end_time        TIME,
    room_no         VARCHAR(50),
    max_marks       NUMERIC(6,2) NOT NULL DEFAULT 100.00 CHECK (max_marks > 0),
    passing_marks   NUMERIC(6,2) NOT NULL DEFAULT 40.00 CHECK (passing_marks >= 0),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (examination_id, subject_id)
);

-- 20. marks
CREATE TABLE marks (
    id              BIGSERIAL PRIMARY KEY,
    examination_id  BIGINT       NOT NULL REFERENCES examinations(id) ON DELETE CASCADE,
    exam_subject_id BIGINT       NOT NULL REFERENCES exam_subjects(id) ON DELETE CASCADE,
    student_id      BIGINT       NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    subject_id      BIGINT       NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    internal_marks  NUMERIC(6,2) NOT NULL DEFAULT 0 CHECK (internal_marks >= 0),
    external_marks  NUMERIC(6,2) NOT NULL DEFAULT 0 CHECK (external_marks >= 0),
    assignment_marks NUMERIC(6,2) NOT NULL DEFAULT 0 CHECK (assignment_marks >= 0),
    total_marks     NUMERIC(6,2) NOT NULL DEFAULT 0 CHECK (total_marks >= 0),
    percentage      NUMERIC(5,2) NOT NULL DEFAULT 0,
    grade           VARCHAR(5),
    grade_point     NUMERIC(4,2) DEFAULT 0,
    is_absent       BOOLEAN      NOT NULL DEFAULT FALSE,
    remarks         VARCHAR(255),
    entered_by      BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (examination_id, subject_id, student_id)
);
CREATE INDEX idx_marks_student_exam ON marks(student_id, examination_id);

-- 21. results
CREATE TABLE results (
    id                BIGSERIAL PRIMARY KEY,
    institution_id    BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    examination_id    BIGINT       NOT NULL REFERENCES examinations(id) ON DELETE CASCADE,
    student_id        BIGINT       NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    semester_id       BIGINT       REFERENCES semesters(id) ON DELETE SET NULL,
    total_credits     NUMERIC(5,1) NOT NULL DEFAULT 0,
    earned_credits    NUMERIC(5,1) NOT NULL DEFAULT 0,
    total_obtained    NUMERIC(8,2) NOT NULL DEFAULT 0,
    total_maximum     NUMERIC(8,2) NOT NULL DEFAULT 0,
    percentage        NUMERIC(5,2) NOT NULL DEFAULT 0,
    sgpa              NUMERIC(4,2) NOT NULL DEFAULT 0,
    cgpa              NUMERIC(4,2) NOT NULL DEFAULT 0,
    result_status     VARCHAR(20)  NOT NULL CHECK (result_status IN ('PASS','FAIL','WITHHELD','ABSENT')),
    published         BOOLEAN      NOT NULL DEFAULT FALSE,
    published_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (examination_id, student_id)
);
CREATE INDEX idx_results_student ON results(student_id);

-- 22. classrooms
CREATE TABLE classrooms (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT      NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    room_number     VARCHAR(40) NOT NULL,
    building        VARCHAR(100),
    floor           VARCHAR(30),
    capacity        INT         NOT NULL DEFAULT 60 CHECK (capacity > 0),
    room_type       VARCHAR(30) NOT NULL DEFAULT 'LECTURE_HALL' CHECK (room_type IN ('LECTURE_HALL','LAB','SEMINAR_HALL','AUDITORIUM')),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','MAINTENANCE','INACTIVE')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (institution_id, room_number)
);

-- 23. timetables
CREATE TABLE timetables (
    id               BIGSERIAL PRIMARY KEY,
    institution_id   BIGINT      NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    academic_year_id BIGINT      REFERENCES academic_years(id) ON DELETE SET NULL,
    course_id        BIGINT      NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    semester_id      BIGINT      NOT NULL REFERENCES semesters(id) ON DELETE CASCADE,
    section_id       BIGINT      NOT NULL REFERENCES sections(id) ON DELETE CASCADE,
    subject_id       BIGINT      NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    faculty_id       BIGINT      NOT NULL REFERENCES faculty(id) ON DELETE CASCADE,
    classroom_id     BIGINT      NOT NULL REFERENCES classrooms(id) ON DELETE CASCADE,
    day_of_week      VARCHAR(15) NOT NULL CHECK (day_of_week IN ('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY')),
    start_time       TIME        NOT NULL,
    end_time         TIME        NOT NULL,
    is_published     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_time > start_time)
);
CREATE INDEX idx_timetables_section_day ON timetables(section_id, day_of_week);
CREATE INDEX idx_timetables_faculty_day ON timetables(faculty_id, day_of_week);
CREATE INDEX idx_timetables_room_day ON timetables(classroom_id, day_of_week);

-- 24. fee_structures
CREATE TABLE fee_structures (
    id               BIGSERIAL PRIMARY KEY,
    institution_id   BIGINT        NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    course_id        BIGINT        NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    semester_id      BIGINT        REFERENCES semesters(id) ON DELETE SET NULL,
    academic_year_id BIGINT        REFERENCES academic_years(id) ON DELETE SET NULL,
    name             VARCHAR(150)  NOT NULL,
    tuition_fee      NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (tuition_fee >= 0),
    exam_fee         NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (exam_fee >= 0),
    lab_fee          NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (lab_fee >= 0),
    other_fee        NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (other_fee >= 0),
    total_fee        NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_fee >= 0),
    due_date         DATE,
    status           VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','ARCHIVED')),
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- 27. scholarships (created before student_fees for optional FK)
CREATE TABLE scholarships (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT        NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    name            VARCHAR(150)  NOT NULL,
    code            VARCHAR(40),
    discount_type   VARCHAR(20)   NOT NULL CHECK (discount_type IN ('PERCENTAGE','FIXED')),
    discount_value  NUMERIC(12,2) NOT NULL CHECK (discount_value >= 0),
    eligibility     TEXT,
    status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE')),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- 25. student_fees
CREATE TABLE student_fees (
    id                BIGSERIAL PRIMARY KEY,
    institution_id    BIGINT        NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    student_id        BIGINT        NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    fee_structure_id  BIGINT        NOT NULL REFERENCES fee_structures(id) ON DELETE RESTRICT,
    scholarship_id    BIGINT        REFERENCES scholarships(id) ON DELETE SET NULL,
    gross_amount      NUMERIC(12,2) NOT NULL CHECK (gross_amount >= 0),
    concession_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (concession_amount >= 0),
    net_amount        NUMERIC(12,2) NOT NULL CHECK (net_amount >= 0),
    paid_amount       NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (paid_amount >= 0),
    due_date          DATE,
    status            VARCHAR(20)   NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PARTIAL','PAID','OVERDUE','WAIVED')),
    remarks           TEXT,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, fee_structure_id)
);
CREATE INDEX idx_student_fees_student ON student_fees(student_id);
CREATE INDEX idx_student_fees_status ON student_fees(status);

-- 26. payments
CREATE TABLE payments (
    id                  BIGSERIAL PRIMARY KEY,
    institution_id      BIGINT        NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    student_fee_id      BIGINT        NOT NULL REFERENCES student_fees(id) ON DELETE RESTRICT,
    student_id          BIGINT        NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    receipt_number      VARCHAR(60)   NOT NULL UNIQUE,
    amount              NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    payment_method      VARCHAR(30)   NOT NULL CHECK (payment_method IN ('CASH','BANK_TRANSFER','UPI','CARD','CHEQUE','DD','ONLINE_GATEWAY')),
    transaction_ref     VARCHAR(120),
    payment_date        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    verification_status VARCHAR(20)   NOT NULL DEFAULT 'VERIFIED' CHECK (verification_status IN ('PENDING','VERIFIED','FAILED','REFUNDED')),
    recorded_by         BIGINT        REFERENCES users(id) ON DELETE SET NULL,
    remarks             TEXT,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_payments_student ON payments(student_id);
CREATE INDEX idx_payments_fee ON payments(student_fee_id);

-- 28. assignments
CREATE TABLE assignments (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    subject_id      BIGINT       NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    section_id      BIGINT       REFERENCES sections(id) ON DELETE SET NULL,
    faculty_id      BIGINT       NOT NULL REFERENCES faculty(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    due_date        TIMESTAMPTZ  NOT NULL,
    max_marks       NUMERIC(6,2) NOT NULL DEFAULT 10.00 CHECK (max_marks > 0),
    attachment_url  VARCHAR(500),
    attachment_name VARCHAR(255),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('DRAFT','ACTIVE','CLOSED')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_assignments_subject ON assignments(subject_id);

-- 29. submissions
CREATE TABLE submissions (
    id               BIGSERIAL PRIMARY KEY,
    assignment_id    BIGINT       NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    student_id       BIGINT       NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    content          TEXT,
    attachment_url   VARCHAR(500),
    attachment_name  VARCHAR(255),
    submitted_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    status           VARCHAR(20)  NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED','LATE','GRADED','RESUBMITTED')),
    marks_obtained   NUMERIC(6,2),
    feedback         TEXT,
    graded_by        BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    graded_at        TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (assignment_id, student_id)
);

-- 30. study_materials
CREATE TABLE study_materials (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    subject_id      BIGINT       NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    semester_id     BIGINT       REFERENCES semesters(id) ON DELETE SET NULL,
    uploaded_by     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    material_type   VARCHAR(30)  NOT NULL DEFAULT 'NOTES' CHECK (material_type IN ('PDF','NOTES','SLIDES','DOCUMENT','VIDEO_LINK','OTHER')),
    file_url        VARCHAR(500),
    file_name       VARCHAR(255),
    file_size_bytes BIGINT,
    visibility      VARCHAR(30)  NOT NULL DEFAULT 'COURSE_STUDENTS',
    download_count  INT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_study_materials_subject ON study_materials(subject_id);

-- 31. announcements
CREATE TABLE announcements (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    department_id   BIGINT       REFERENCES departments(id) ON DELETE SET NULL,
    author_id       BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    content         TEXT         NOT NULL,
    audience        VARCHAR(30)  NOT NULL DEFAULT 'ALL' CHECK (audience IN ('ALL','STUDENTS','FACULTY','PARENTS','DEPARTMENT')),
    priority        VARCHAR(20)  NOT NULL DEFAULT 'NORMAL' CHECK (priority IN ('LOW','NORMAL','HIGH','URGENT')),
    is_pinned       BOOLEAN      NOT NULL DEFAULT FALSE,
    expires_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_announcements_inst ON announcements(institution_id, created_at DESC);

-- 32. notifications
CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    message         TEXT         NOT NULL,
    category        VARCHAR(40)  NOT NULL DEFAULT 'GENERAL' CHECK (category IN ('GENERAL','ATTENDANCE','EXAM','RESULT','ASSIGNMENT','FEE','ANNOUNCEMENT','MESSAGE')),
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMPTZ,
    action_url      VARCHAR(300),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_notifications_user_read ON notifications(user_id, is_read, created_at DESC);

-- supporting: notification_preferences
CREATE TABLE notification_preferences (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT  NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    attendance_alerts   BOOLEAN NOT NULL DEFAULT TRUE,
    exam_alerts         BOOLEAN NOT NULL DEFAULT TRUE,
    result_alerts       BOOLEAN NOT NULL DEFAULT TRUE,
    assignment_alerts   BOOLEAN NOT NULL DEFAULT TRUE,
    fee_alerts          BOOLEAN NOT NULL DEFAULT TRUE,
    announcements       BOOLEAN NOT NULL DEFAULT TRUE,
    email_digest        BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 33. messages
CREATE TABLE messages (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT      NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    sender_id       BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    recipient_id    BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject         VARCHAR(200),
    body            TEXT        NOT NULL,
    is_read         BOOLEAN     NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_messages_recipient ON messages(recipient_id, is_read, created_at DESC);
CREATE INDEX idx_messages_sender ON messages(sender_id, created_at DESC);

-- 34. academic_calendar
CREATE TABLE academic_calendar (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    event_type      VARCHAR(30)  NOT NULL DEFAULT 'EVENT' CHECK (event_type IN ('HOLIDAY','EXAM','EVENT','DEADLINE','WORKSHOP','VACATION')),
    start_date      DATE         NOT NULL,
    end_date        DATE         NOT NULL,
    department_id   BIGINT       REFERENCES departments(id) ON DELETE SET NULL,
    created_by      BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CHECK (end_date >= start_date)
);

-- 35. audit_logs
CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    institution_id  BIGINT       REFERENCES institutions(id) ON DELETE SET NULL,
    actor_user_id   BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    actor_username  VARCHAR(100),
    action          VARCHAR(80)  NOT NULL,
    entity_type     VARCHAR(80)  NOT NULL,
    entity_id       VARCHAR(80),
    details         TEXT,
    ip_address      VARCHAR(60),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_logs_inst_time ON audit_logs(institution_id, created_at DESC);
CREATE INDEX idx_audit_logs_actor ON audit_logs(actor_user_id);

-- supporting: contact_inquiries (public website contact form)
CREATE TABLE contact_inquiries (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    email       VARCHAR(150) NOT NULL,
    institution VARCHAR(200),
    phone       VARCHAR(40),
    subject     VARCHAR(200),
    message     TEXT         NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'NEW',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
