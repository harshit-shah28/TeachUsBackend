# Teach Us – Phase 3 Report (Academic Modules, Results, Downloads, Live Dashboards & Notifications)

## 1. Baseline Status Summary (Pre-Phase 3 Inspection)
- **Backend Repository**: `C:\Users\shahh\AndroidStudioProjects\TeachUsBackend` (Git `master` initialized, no commits yet; Phase 2 verified with 34 passing tests, MariaDB `teachus_db` at Flyway V1).
- **Android Repository**: `C:\Users\shahh\AndroidStudioProjects\TeachUsStudent` (Git `master` initialized, no commits yet; contains both Student and Parent flows; no separate Parent APK directory created yet—Phase 6+ target).
- **Contract Alignment Findings**:
  - Relative download paths (`"materials/{id}/download"`, `"notices/{id}/attachment"`) required by Retrofit `@GET @Url`.
  - Numeric semester string `"5"` required by `NotesDashboardFragment` spinner matching.
  - Exact JSON keys `"isChanged"` on `TimetableEntryDto` and `"read"` on `NoticeDto` / `NotificationDto`.

---

## 2. Phase 3 Implementation Summary

### A. Database Migration (`V2__academic_modules.sql`)
Preserved `V1__initial_schema.sql` untouched and added `src/main/resources/db/migration/V2__academic_modules.sql` creating 13 tables with foreign keys, unique constraints, and indexes (compatible with MariaDB 10.4+ and H2):
- `subjects`, `student_subject_enrollments`
- `attendance_policies`, `attendance_sessions`, `attendance_records`
- `timetable_slots`
- `exams`, `exam_confirmations`, `exam_results`
- `notices`, `notice_reads`
- `study_materials`
- `notifications`

### B. Academic Modules & Endpoints Added (14 New API Operations; Total 31 OpenAPI Paths)
1. **Attendance**: `GET /api/v1/attendance/overview`, `GET /api/v1/attendance/history`
   - Weighted formula (`PRESENT=1.0`, `ON_DUTY=1.0`, `EXCUSED=1.0`, `MEDICAL=1.0`, `LATE=0.5`, `ABSENT=0.0`, `CANCELLED=-1.0` excluded), subject-wise breakdown, monthly chronological trend, shortage alerts, and `lecturesNeeded`.
2. **Timetable**: `GET /api/v1/timetable`
   - Supports `studentId`, `date`, `weekOffset`, `subjectId`; college timezone aware; division-scoped; includes `isChanged` & `changeAlertNote`.
3. **Examinations**: `GET /api/v1/exams`, `POST /api/v1/exams/{examId}/confirm`
   - Supports `UPCOMING`/`ONGOING`/`COMPLETED` filtering, linked marks/grades, seat assignment, and **STUDENT-only** confirmation (`PARENT` rejected with `403 ROLE_FORBIDDEN`).
4. **Results**: `GET /api/v1/results`, `GET /api/v1/results/semesters/{semesterId}`
   - Subject-wise marks, passing threshold, grade, semester totals/percentage, and overall consolidated summary.
5. **Notices**: `GET /api/v1/notices`, `POST /api/v1/notices/{noticeId}/read`, `GET /api/v1/notices/{noticeId}/attachment`
   - Scoped by college/department/course/semester/division, category/query/sort filtering, per-user read tracking (`notice_reads`), and authorized attachment download.
6. **Study Materials**: `GET /api/v1/materials`, `GET /api/v1/materials/{materialId}/download`
   - Course/subject/semester/query filtering and path-traversal-safe authorized file streaming via `AcademicFileStorageService`.
7. **Notifications & FCM**: `GET /api/v1/notifications`, `POST /api/v1/notifications/{notificationId}/read`, `POST /api/v1/notifications/fcm-token`
   - Recipient-only inbox & mark-read (IDOR protected) plus `NotificationService.createAndDispatch(...)` wired to `FcmPushGateway` (`HttpFcmPushGateway`).
8. **Live Dashboards & Ward Summary**:
   - `StudentPortalService.getDashboard` & `ParentPortalService.getDashboard` / `getLinkedWards` now return live `todayTimetable`, `recentAttendance`, `recentNotices`, `latestMaterials`, `upcomingExams`, `recentNotifications`, and counters.

### C. Idempotent Dev Academic Seeder (`AcademicDevDataInitializer`)
- Runs in `dev` profile (`@Order(2)`) when `subjects` is empty and existing `student1` / `student2` exist.
- Seeds 6 subjects, 21 attendance sessions/records, 12 timetable slots, 6 exams, 3 results, 4 notices, 3 study materials, 6 notifications, and 4 real PDF documents under `./storage/` (`storage/` added to `.gitignore`).

---

## 3. Verification Results
- **Automated Tests (`.\mvnw.cmd clean test` & `.\mvnw.cmd verify`)**: **41/41 passed, 0 failures, 0 errors, 0 skipped**.
  - `AcademicModulesIntegrationTest`: 7 integration tests covering weighted attendance & shortage math, timetable `isChanged` & filters, exam confirmation & parent restriction, results totals/grades, notice scoping/read/PDF download, study materials semester filtering/PDF download, notifications IDOR & FCM gateway invocation, live Student & Parent dashboards, and cross-student / unlinked-ward / cross-college / faculty isolation.
  - All 34 existing Phase 2 tests continued passing without regression.
- **Live Server & MariaDB Verification (`http://localhost:8080`, `teachus_db`)**:
  - Flyway migrated `teachus_db` cleanly to version `2` (`academic modules`, `success=1`).
  - `GET /actuator/health` -> `200 UP`; `GET /swagger-ui/index.html` -> `200`; `GET /v3/api-docs` -> 31 paths; `GET /api/v1/attendance/overview` (unauth) -> `401`.
  - MariaDB seeded row counts verified (`subjects=6`, `sessions=21`, `att_records=21`, `timetable=12`, `exams=6`, `results=3`, `notices=4`, `materials=3`, `notifications=6`) and 4 PDF files created in `./storage/`.

## 4. Known Notes / Future Phases
- `HttpFcmPushGateway` is active and safe-guarded via `teachus.fcm.enabled=false` until real Firebase server credentials/endpoint are configured in staging/production.
- Separate Faculty/Admin write endpoints (marking attendance, publishing notices/exams/results, uploading materials) remain out of scope for Student/Parent APKs unless requested later.
- Android UI & Retrofit wiring updates in `TeachUsStudent` (including the Results view) are queued for **Phase 4** pending user approval.
