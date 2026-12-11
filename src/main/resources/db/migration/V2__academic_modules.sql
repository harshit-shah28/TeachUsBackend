CREATE TABLE subjects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    faculty_name VARCHAR(150) NOT NULL,
    credits INT NOT NULL DEFAULT 4,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_subjects_public_id UNIQUE (public_id),
    CONSTRAINT uk_subjects_college_code_sem UNIQUE (college_id, code, semester_id),
    CONSTRAINT fk_subjects_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_subjects_department FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_subjects_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_subjects_semester FOREIGN KEY (semester_id) REFERENCES semesters(id)
) ENGINE=InnoDB;

CREATE INDEX idx_subjects_college_sem ON subjects(college_id, semester_id);

CREATE TABLE student_subject_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sse_student_subject UNIQUE (student_id, subject_id),
    CONSTRAINT fk_sse_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_sse_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB;

CREATE TABLE attendance_policies (
    id BIGINT NOT NULL AUTO_INCREMENT,
    college_id BIGINT NOT NULL,
    minimum_percentage DECIMAL(5,2) NOT NULL DEFAULT 75.00,
    count_medical_as_present BOOLEAN NOT NULL DEFAULT TRUE,
    count_on_duty_as_present BOOLEAN NOT NULL DEFAULT TRUE,
    present_weight DECIMAL(4,2) NOT NULL DEFAULT 1.00,
    late_weight DECIMAL(4,2) NOT NULL DEFAULT 0.50,
    on_duty_weight DECIMAL(4,2) NOT NULL DEFAULT 1.00,
    excused_weight DECIMAL(4,2) NOT NULL DEFAULT 1.00,
    medical_weight DECIMAL(4,2) NOT NULL DEFAULT 1.00,
    absent_weight DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_att_policy_college UNIQUE (college_id),
    CONSTRAINT fk_att_policy_college FOREIGN KEY (college_id) REFERENCES colleges(id)
) ENGINE=InnoDB;

CREATE TABLE attendance_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    class_division VARCHAR(32) NULL,
    session_date DATE NOT NULL,
    start_time VARCHAR(16) NOT NULL,
    end_time VARCHAR(16) NOT NULL,
    faculty_name VARCHAR(150) NOT NULL,
    topic VARCHAR(200) NULL,
    cancelled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_att_sessions_public_id UNIQUE (public_id),
    CONSTRAINT fk_att_sessions_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_att_sessions_subject FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_att_sessions_semester FOREIGN KEY (semester_id) REFERENCES semesters(id)
) ENGINE=InnoDB;

CREATE INDEX idx_att_sessions_college_date ON attendance_sessions(college_id, semester_id, session_date);

CREATE TABLE attendance_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL,
    remarks VARCHAR(255) NULL,
    weight_override DECIMAL(4,2) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_att_rec_public_id UNIQUE (public_id),
    CONSTRAINT uk_att_rec_session_student UNIQUE (session_id, student_id),
    CONSTRAINT fk_att_rec_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_att_rec_session FOREIGN KEY (session_id) REFERENCES attendance_sessions(id),
    CONSTRAINT fk_att_rec_student FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB;

CREATE INDEX idx_att_rec_student_status ON attendance_records(student_id, status);

CREATE TABLE timetable_slots (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    class_division VARCHAR(32) NULL,
    day_of_week VARCHAR(16) NOT NULL,
    slot_date DATE NULL,
    start_time VARCHAR(16) NOT NULL,
    end_time VARCHAR(16) NOT NULL,
    faculty_name VARCHAR(150) NOT NULL,
    classroom VARCHAR(80) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SCHEDULED',
    is_changed BOOLEAN NOT NULL DEFAULT FALSE,
    change_alert_note VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_timetable_public_id UNIQUE (public_id),
    CONSTRAINT fk_timetable_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_timetable_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_timetable_semester FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_timetable_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB;

CREATE INDEX idx_timetable_class_scope ON timetable_slots(college_id, course_id, semester_id, class_division);

CREATE TABLE exams (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    exam_type VARCHAR(24) NOT NULL,
    status VARCHAR(24) NOT NULL,
    exam_date DATE NOT NULL,
    start_time VARCHAR(16) NOT NULL,
    end_time VARCHAR(16) NOT NULL,
    venue VARCHAR(150) NOT NULL,
    instructions TEXT NULL,
    max_marks INT NOT NULL DEFAULT 100,
    passing_marks INT NOT NULL DEFAULT 40,
    requires_confirmation BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_exams_public_id UNIQUE (public_id),
    CONSTRAINT fk_exams_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_exams_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_exams_semester FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_exams_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB;

CREATE INDEX idx_exams_scope_status ON exams(college_id, course_id, semester_id, status);

CREATE TABLE exam_confirmations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    confirmed BOOLEAN NOT NULL DEFAULT TRUE,
    seat_number VARCHAR(32) NULL,
    confirmed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_exam_conf_exam_student UNIQUE (exam_id, student_id),
    CONSTRAINT fk_exam_conf_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_exam_conf_student FOREIGN KEY (student_id) REFERENCES students(id)
) ENGINE=InnoDB;

CREATE TABLE exam_results (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    exam_id BIGINT NULL,
    exam_session_name VARCHAR(150) NOT NULL,
    exam_type VARCHAR(24) NOT NULL,
    max_marks INT NOT NULL,
    passing_marks INT NOT NULL,
    obtained_marks INT NOT NULL,
    grade VARCHAR(16) NULL,
    passed BOOLEAN NOT NULL DEFAULT TRUE,
    remarks VARCHAR(255) NULL,
    published_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_exam_results_public_id UNIQUE (public_id),
    CONSTRAINT uk_exam_results_student_sem_sub_type UNIQUE (student_id, semester_id, subject_id, exam_type),
    CONSTRAINT fk_exam_results_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_exam_results_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_exam_results_semester FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_exam_results_subject FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_exam_results_exam FOREIGN KEY (exam_id) REFERENCES exams(id)
) ENGINE=InnoDB;

CREATE INDEX idx_exam_results_student_sem ON exam_results(college_id, student_id, semester_id);

CREATE TABLE notices (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    department_id BIGINT NULL,
    course_id BIGINT NULL,
    semester_id BIGINT NULL,
    class_division VARCHAR(32) NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(32) NOT NULL,
    publishing_authority VARCHAR(150) NOT NULL,
    published_at DATETIME(6) NOT NULL,
    attachment_name VARCHAR(255) NULL,
    attachment_type VARCHAR(32) NULL,
    attachment_size_bytes BIGINT NOT NULL DEFAULT 0,
    attachment_storage_key VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_notices_public_id UNIQUE (public_id),
    CONSTRAINT fk_notices_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_notices_department FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_notices_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_notices_semester FOREIGN KEY (semester_id) REFERENCES semesters(id)
) ENGINE=InnoDB;

CREATE INDEX idx_notices_college_cat_pub ON notices(college_id, category, published_at);

CREATE TABLE notice_reads (
    id BIGINT NOT NULL AUTO_INCREMENT,
    notice_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    read_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_notice_reads_notice_user UNIQUE (notice_id, user_id),
    CONSTRAINT fk_notice_reads_notice FOREIGN KEY (notice_id) REFERENCES notices(id),
    CONSTRAINT fk_notice_reads_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE study_materials (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    faculty_name VARCHAR(150) NOT NULL,
    uploaded_date DATE NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(24) NOT NULL,
    file_size_bytes BIGINT NOT NULL DEFAULT 0,
    storage_key VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_study_materials_public_id UNIQUE (public_id),
    CONSTRAINT fk_study_materials_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_study_materials_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_study_materials_semester FOREIGN KEY (semester_id) REFERENCES semesters(id),
    CONSTRAINT fk_study_materials_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB;

CREATE INDEX idx_study_materials_scope ON study_materials(college_id, semester_id, subject_id);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(64) NOT NULL,
    college_id BIGINT NOT NULL,
    recipient_user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(32) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at DATETIME(6) NULL,
    target_screen VARCHAR(64) NULL,
    target_id VARCHAR(64) NULL,
    fcm_dispatched BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_notifications_public_id UNIQUE (public_id),
    CONSTRAINT fk_notifications_college FOREIGN KEY (college_id) REFERENCES colleges(id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (recipient_user_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE INDEX idx_notifications_user_read ON notifications(recipient_user_id, is_read, created_at);
