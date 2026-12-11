# Teach Us – Faculty & Admin APK API Gap Analysis

**Purpose**: Identify what is currently implemented vs what must be built in **Phase 3** before developing or integrating the **Teach Us Faculty & Admin APK**.  
**Policy**: No mock or placeholder CRUD endpoints have been added beyond the RBAC verification probes.

---

## 1. Currently Implemented Capabilities (Phase 2)

| Capability | Endpoint / Component | Current Behavior |
|---|---|---|
| **Authentication & Token Lifecycle** | `POST /api/v1/auth/login`, `/refresh`, `/logout`, `/me`, `/change-password`, `/forgot-password`, `/verify-otp`, `/reset-password` | Fully functional for `FACULTY` and `ADMIN` accounts (`expectedRole="FACULTY"` or `"ADMIN"` supported). |
| **FCM Push Token Registration** | `POST /api/v1/notifications/fcm-token` | Functional for `FACULTY` and `ADMIN` devices. |
| **Faculty RBAC Probe** | `GET /api/v1/faculty/status` | Protected by `hasAnyRole('FACULTY', 'ADMIN')`; returns `userId` and `role`. |
| **Admin RBAC Probe** | `GET /api/v1/admin/status` | Protected by `hasRole('ADMIN')`; returns `userId` and `role`. |
| **Core Schema Entities** | `colleges`, `departments`, `courses`, `academic_years`, `semesters`, `roles`, `users`, `students`, `parents`, `student_parent_mappings` | Schema tables and JPA entities exist for academic hierarchy and student/parent users. |

---

## 2. Faculty APK Gap Analysis (7 Required Functional Areas)

| # | Area | Missing Database Tables / Entities | Missing Endpoints (Proposed `/api/v1/faculty/...`) | Required RBAC & Scoping Rules |
|---|---|---|---|---|
| 1 | **Faculty Profile & Dashboard** | `faculty` (user_id, college_id, department_id, employee_code, designation, qualification), `faculty_subject_assignments` | `GET /faculty/dashboard`, `GET /faculty/profile`, `PUT /faculty/profile` | `ROLE_FACULTY` / `ROLE_ADMIN`; strictly scoped to `faculty.college_id` |
| 2 | **Assigned Subjects & Class/Division Rosters** | `subjects` (college_id, course_id, semester_id, code, name, credits), `student_enrollments`, `faculty_subject_assignments` | `GET /faculty/subjects`, `GET /faculty/subjects/{subjectId}/students?division=...` | Faculty may only view students enrolled in subjects/divisions assigned to them in their own college |
| 3 | **Attendance Marking & Modification** | `attendance_sessions` (subject_id, faculty_id, session_date, start_time, end_time, division, locked), `attendance_records` (session_id, student_id, status `PRESENT/ABSENT/LATE`, marked_by, marked_at), `attendance_audit_log` | `POST /faculty/attendance/sessions`, `PUT /faculty/attendance/sessions/{sessionId}`, `GET /faculty/attendance/sessions?subjectId=&date=` | Must validate `faculty` owns subject assignment + same `college_id`; maintain recalculation & audit trail on edits |
| 4 | **Timetable & Lecture Schedule** | `timetable_slots` (college_id, course_id, semester_id, division, subject_id, faculty_id, day_of_week, start_time, end_time, room) | `GET /faculty/timetable?date=&weekOffset=` | Return only lectures in `faculty.college_id` assigned to authenticated faculty |
| 5 | **Study Material Upload & Management** | `study_materials` (college_id, subject_id, semester_id, faculty_id, title, description, file_key, file_name, mime_type, size_bytes, active) | `POST /faculty/materials` (`multipart/form-data`), `GET /faculty/materials`, `DELETE /faculty/materials/{materialId}` | Validate MIME/extension allowlist & size cap; store outside webroot/object store; owner or Admin delete only |
| 6 | **Notice Creation & Targeted Publishing** | `notices` (college_id, created_by, target_role, department_id, course_id, semester_id, category, title, body, attachment_key, pinned, published_at), `notice_reads` | `POST /faculty/notices`, `GET /faculty/notices`, `PUT /faculty/notices/{id}`, `DELETE /faculty/notices/{id}` | Faculty can target only courses/departments in their own college; edit/delete own notices only |
| 7 | **Exam Invigilation / Marks / Attendance Alerts** | `exams`, `exam_marks`, `notifications` | `GET /faculty/exams`, `POST /faculty/exams/{examId}/marks`, `POST /faculty/alerts/attendance-shortage` | Validate subject/exam belongs to faculty's assignment and `college_id` |

---

## 3. Admin APK Gap Analysis (8 Required Functional Areas)

| # | Area | Missing Database Tables / Entities | Missing Endpoints (Proposed `/api/v1/admin/...`) | Required RBAC & Tenant Isolation Rules |
|---|---|---|---|---|
| 1 | **Admin Dashboard & Analytics** | Aggregate queries across `users`, `students`, `faculty`, `attendance_records`, `login_attempts` | `GET /admin/dashboard` | `ROLE_ADMIN`; all counts/averages strictly filtered by `admin.college_id` |
| 2 | **College Settings Management** | Existing `colleges` table (`timezone`, `date_format`, `time_format`, `min_attendance_percentage`, `active`) | `GET /admin/college`, `PUT /admin/college` | Admin may update only their own `college_id` (super-admin multi-college creation requires explicit design if needed) |
| 3 | **Department, Course, Academic Year & Semester CRUD** | Existing `departments`, `courses`, `academic_years`, `semesters`, plus missing `subjects` | `GET/POST/PUT /admin/departments`, `/admin/courses`, `/admin/academic-years`, `/admin/semesters`, `/admin/subjects` | Enforce college ownership on every parent FK (`department.college_id == admin.college_id`, etc.) |
| 4 | **User Provisioning (Student / Parent / Faculty)** | Existing `users`, `students`, `parents`, plus missing `faculty` | `POST /admin/users/students`, `POST /admin/users/parents`, `POST /admin/users/faculty`, `GET /admin/users?role=&active=` | Generate secure temporary credentials / invite flow; BCrypt-12 hash; never return `password_hash` |
| 5 | **Account Activation, Lock & Contact-Edit Policy** | Existing `users` (`active`, `account_locked`, `locked_until`), `students` (`can_edit_contact_details`) | `PATCH /admin/users/{userId}/status`, `POST /admin/users/{userId}/unlock`, `PATCH /admin/students/{studentId}/contact-edit-policy` | Enforce target user belongs to `admin.college_id`; on deactivation, immediately revoke refresh tokens |
| 6 | **Student-Parent Mapping Management** | Existing `student_parent_mappings` | `POST /admin/mappings`, `DELETE /admin/mappings/{mappingId}`, `GET /admin/mappings` | **CRITICAL**: Server must reject linking a student and parent from different `college_id` values (`400`/`403`) |
| 7 | **Master Timetable & Faculty Assignments** | `faculty_subject_assignments`, `timetable_slots` | `POST/DELETE /admin/faculty-assignments`, `POST/PUT/DELETE /admin/timetable` | Detect room/faculty time-slot conflicts within the college |
| 8 | **Exam Schedule Management, College Notices & Audit Logs** | `exams`, `notices`, `audit_logs` | `POST/PUT/DELETE /admin/exams`, `POST/DELETE /admin/notices`, `GET /admin/audit-logs` | Immutable audit log for admin privilege actions (user lock, deactivation, mapping changes, marks edits) |

---

## 4. Database Migration Roadmap (Phase 3)

- **V2__faculty_and_academics.sql**: `faculty`, `subjects`, `faculty_subject_assignments`, `student_enrollments`, `timetable_slots`
- **V3__attendance_exams_notices_materials.sql**: `attendance_sessions`, `attendance_records`, `exams`, `exam_confirmations`, `notices`, `notice_reads`, `study_materials`, `notifications`, `audit_logs`
- Every new table must include `college_id` (direct or via verified non-cross-tenant parent FK) and indexes on `(college_id, ...)` to preserve multi-tenant query performance and isolation.
