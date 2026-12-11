# Teach Us – Student APK API Mapping

**Android App**: `TeachUsStudent` (`STUDENT` role flow)  
**Backend Base Path**: `/api/v1`  
**Verified Against**: `AuthController`, `StudentController`, `AttendanceController`, `TimetableController`, `ExamController`, `ResultController`, `NoticeController`, `StudyMaterialController`, `NotificationController`, `AuthApiService`, `StudentApiService`, `AcademicApiService`

---

## 1. Ready & Verified Endpoints (Phase 2 + Phase 3)

All endpoints below are implemented, security-tested, and contract-verified against `TeachUsStudent` Java DTOs.

| Screen / Feature | Android Service Method | Backend Endpoint | Auth / Role | Contract Status |
|---|---|---|---|---|
| **Login Screen** | `AuthApiService.login(...)` | `POST /api/v1/auth/login` | Public (`expectedRole="STUDENT"`) | **READY** |
| **Auto Token Refresh** | `AuthApiService.refreshToken(...)` | `POST /api/v1/auth/refresh` | Public (Refresh JWT) | **READY** |
| **Cold Launch Session Check** | `AuthApiService.getCurrentUser()` | `GET /api/v1/auth/me` | `Bearer` | **READY** |
| **Forgot / Verify / Reset / Change Password** | `AuthApiService.*` | `/api/v1/auth/*` | Public / `Bearer` | **READY** |
| **Logout** | `AuthApiService.logout(...)` | `POST /api/v1/auth/logout` | `Bearer` | **READY** |
| **Student Dashboard (Live)** | `StudentApiService.getStudentDashboard()` | `GET /api/v1/student/dashboard` | `ROLE_STUDENT` | **READY** — Live `todayTimetable`, `recentAttendance`, `recentNotices`, `latestMaterials`, `upcomingExams`, `recentNotifications`, attendance stats & counters |
| **Student Profile View & Edit** | `StudentApiService.getStudentProfile()`, `updateStudentProfile(...)` | `GET/PUT /api/v1/student/profile` | `ROLE_STUDENT` | **READY** |
| **Attendance Overview & Analytics** | `AcademicApiService.getAttendanceOverview(studentId, academicYear, semester)` | `GET /api/v1/attendance/overview` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Weighted calculation, subject breakdown, monthly trend, shortage alerts, policy |
| **Attendance History** | `AcademicApiService.getAttendanceHistory(studentId, subjectId, month, year)` | `GET /api/v1/attendance/history` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** |
| **Timetable (Daily & Weekly)** | `AcademicApiService.getTimetable(studentId, date, weekOffset, subjectId)` | `GET /api/v1/timetable` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Includes `isChanged` & `changeAlertNote` |
| **Examinations List** | `AcademicApiService.getExams(studentId, status)` | `GET /api/v1/exams` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Includes `seatNumber`, `confirmedByStudent`, linked `obtainedMarks`, `grade` |
| **Exam Confirmation** | `AcademicApiService.confirmExam(examId, body)` | `POST /api/v1/exams/{examId}/confirm` | **`ROLE_STUDENT` only** | **READY** — Persists `exam_confirmations`; parents receive `403 ROLE_FORBIDDEN` |
| **Examination Results** | *(Phase 4 Android UI wiring)* | `GET /api/v1/results`, `GET /api/v1/results/semesters/{semesterId}` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Subject marks, semester totals, percentage, passing status, grade |
| **Notices Feed** | `AcademicApiService.getNotices(studentId, category, query, sort)` | `GET /api/v1/notices` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Scoped by college/dept/course/semester/division + per-user read status |
| **Mark Notice Read** | `AcademicApiService.markNoticeRead(noticeId)` | `POST /api/v1/notices/{noticeId}/read` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** |
| **Notice Attachment Download** | `AcademicApiService.downloadAuthorizedFile(attachmentEndpoint)` | `GET /api/v1/notices/{noticeId}/attachment` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Relative endpoint `"notices/{id}/attachment"` |
| **Study Materials List** | `AcademicApiService.getStudyMaterials(studentId, subjectId, semester, query)` | `GET /api/v1/materials` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Matches numeric `"5"` or `"Semester 5"` |
| **Study Material Download** | `AcademicApiService.downloadAuthorizedFile(downloadEndpoint)` | `GET /api/v1/materials/{materialId}/download` | `ROLE_STUDENT` / `ROLE_PARENT` | **READY** — Relative endpoint `"materials/{id}/download"`, path-safe local storage streaming |
| **Notifications & FCM** | `getNotifications()`, `markNotificationRead(id)`, `registerFcmToken(...)` | `GET /api/v1/notifications`, `POST /{id}/read`, `POST /fcm-token` | `Bearer` | **READY** — Ownership-enforced (`403` on other user's notification) |

---

## 2. Student Security & Isolation Rules Verified

- Students requesting another student's `studentId` on any academic endpoint receive `403 ROLE_FORBIDDEN`.
- Notice read status (`notice_reads`) and notification read status (`notifications.is_read`) are tracked strictly per authenticated user.
- Cross-college file downloads (`notices/{id}/attachment`, `materials/{id}/download`) and exam confirmations return `403 ROLE_FORBIDDEN`.
