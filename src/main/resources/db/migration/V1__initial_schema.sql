CREATE TABLE colleges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(180) NOT NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Kolkata',
    date_format VARCHAR(32) NOT NULL DEFAULT 'dd MMM yyyy',
    time_format VARCHAR(32) NOT NULL DEFAULT 'hh:mm a',
    min_attendance_percentage DECIMAL(5,2) NOT NULL DEFAULT 75.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_colleges_code UNIQUE (code)
) ENGINE=InnoDB;

CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    college_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_departments_college_code UNIQUE (college_id, code),
    CONSTRAINT fk_departments_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB;

CREATE TABLE courses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    college_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    duration_years INT NOT NULL DEFAULT 4,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_courses_college_code UNIQUE (college_id, code),
    CONSTRAINT fk_courses_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_courses_department FOREIGN KEY (department_id) REFERENCES departments(id)
) ENGINE=InnoDB;

CREATE TABLE academic_years (
    id BIGINT NOT NULL AUTO_INCREMENT,
    college_id BIGINT NOT NULL,
    label VARCHAR(32) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    current_year BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_academic_years_college_label UNIQUE (college_id, label),
    CONSTRAINT fk_academic_years_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB;

CREATE TABLE semesters (
    id BIGINT NOT NULL AUTO_INCREMENT,
    course_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_number INT NOT NULL,
    label VARCHAR(64) NOT NULL,
    current_semester BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_semesters_course_year_num UNIQUE (course_id, academic_year_id, semester_number),
    CONSTRAINT fk_semesters_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_semesters_academic_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(id)
) ENGINE=InnoDB;

CREATE TABLE roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(32) NOT NULL,
    description VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    username VARCHAR(100) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(150) NOT NULL,
    phone VARCHAR(32) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    account_locked BOOLEAN NOT NULL DEFAULT FALSE,
    locked_until DATETIME(6) NULL,
    last_login_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_public_id UNIQUE (public_id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB;

CREATE INDEX idx_users_college_role ON users(college_id, role_id);

CREATE TABLE students (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    college_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    enrollment_number VARCHAR(64) NOT NULL,
    roll_number VARCHAR(64) NOT NULL,
    class_division VARCHAR(32) NULL,
    avatar_url VARCHAR(500) NULL,
    alternate_phone VARCHAR(32) NULL,
    address VARCHAR(500) NULL,
    date_of_birth VARCHAR(32) NULL,
    blood_group VARCHAR(16) NULL,
    guardian_name VARCHAR(150) NULL,
    guardian_phone VARCHAR(32) NULL,
    guardian_relation VARCHAR(64) NULL,
    can_edit_contact_details BOOLEAN NOT NULL DEFAULT TRUE,
    attendance_percentage DECIMAL(5,2) NOT NULL DEFAULT 85.00,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_students_user UNIQUE (user_id),
    CONSTRAINT uk_students_enrollment UNIQUE (enrollment_number),
    CONSTRAINT uk_students_college_roll_sem UNIQUE (college_id, roll_number, semester_id),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_students_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_students_department FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_students_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_students_academic_year FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_students_semester FOREIGN KEY (semester_id) REFERENCES semesters(id)
) ENGINE=InnoDB;

CREATE INDEX idx_students_college ON students(college_id);
CREATE INDEX idx_students_course_sem ON students(course_id, semester_id);

CREATE TABLE parents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    college_id BIGINT NOT NULL,
    relation_label VARCHAR(64) NOT NULL,
    occupation VARCHAR(120) NULL,
    address VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_parents_user UNIQUE (user_id),
    CONSTRAINT fk_parents_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_parents_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB;

CREATE TABLE student_parent_mappings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL,
    relationship VARCHAR(64) NOT NULL,
    primary_contact BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_spm_student_parent UNIQUE (student_id, parent_id),
    CONSTRAINT fk_spm_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_spm_parent FOREIGN KEY (parent_id) REFERENCES parents(id)
) ENGINE=InnoDB;

CREATE INDEX idx_spm_parent ON student_parent_mappings(parent_id, active);

CREATE TABLE refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    jti VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT uk_refresh_tokens_jti UNIQUE (jti),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id, revoked);

CREATE TABLE revoked_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    jti VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6) NOT NULL,
    reason VARCHAR(64) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_revoked_tokens_jti UNIQUE (jti),
    CONSTRAINT fk_revoked_tokens_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE INDEX idx_revoked_tokens_expires ON revoked_tokens(expires_at);

CREATE TABLE password_reset_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    verification_token VARCHAR(128) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    reset_token VARCHAR(128) NULL,
    expires_at DATETIME(6) NOT NULL,
    verified_at DATETIME(6) NULL,
    used_at DATETIME(6) NULL,
    attempts INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_prt_verification UNIQUE (verification_token),
    CONSTRAINT uk_prt_reset UNIQUE (reset_token),
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE login_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    identifier VARCHAR(180) NOT NULL,
    ip_address VARCHAR(64) NOT NULL,
    failed_count INT NOT NULL DEFAULT 0,
    last_failed_at DATETIME(6) NULL,
    locked_until DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_login_attempts_id_ip UNIQUE (identifier, ip_address)
) ENGINE=InnoDB;

CREATE TABLE user_fcm_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    fcm_token VARCHAR(512) NOT NULL,
    platform VARCHAR(32) NOT NULL DEFAULT 'ANDROID',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_fcm_token UNIQUE (user_id, fcm_token),
    CONSTRAINT fk_user_fcm_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

INSERT INTO roles (name, description, created_at, updated_at) VALUES
('STUDENT', 'Student portal role', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('PARENT', 'Parent portal role', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('FACULTY', 'Faculty portal role', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('ADMIN', 'College Administrator role', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6));