# Teach Us – Parent APK API Mapping

**Android App**: Separate `TeachUsParent` APK (planned Phase 6) & current `TeachUsStudent` `PARENT` flow  
**Backend Base Path**: `/api/v1`  
**Verified Against**: `AuthController`, `ParentController`, `AttendanceController`, `TimetableController`, `ExamController`, `ResultController`, `NoticeController`, `StudyMaterialController`, `NotificationController`

---

## 1. Ready & Verified Endpoints (Phase 2 + Phase 3)

| Screen / Feature | Android Service Method | Backend Endpoint | Auth / Role | Contract Status |
|---|---|---|---|---|
| **Login / Refresh / Me / Logout** | `AuthApiService.*` | `/api/v1/auth/*` | Public / `Bearer` | **READY** — Filtered authorized `wards` and `activeWardId` |
| **Linked Wards Switcher** | `ParentApiService.getLinkedWards()` | `GET /api/v1/parent/wards` | `ROLE_PARENT` | **READY** — Live `todayLecturesCount`, `unreadNoticesCount`, `upcomingExamsCount`, `attendancePercentage` |
| **Parent Dashboard (Ward-Scoped)** | `ParentApiService.getParentDashboard(wardId)` | `GET /api/v1/parent/dashboard?wardId={wardId}` | `ROLE_PARENT` | **READY** — Populated live academic sections for `activeWard` |
| **Parent Profile View & Edit** | `ParentApiService.getParentProfile()`, `updateParentProfile(...)` | `GET/PUT /api/v1/parent/profile` | `ROLE_PARENT` | **READY** |
| **Selected Ward Profile** | `ParentApiService.getWardProfile(wardId)` | `GET /api/v1/parent/wards/{wardId}/profile` | `ROLE_PARENT` | **READY** — Read-only (`canEditContactDetails=false`) |
| **Ward Attendance Overview & History** | `AcademicApiService.getAttendanceOverview(...)`, `getAttendanceHistory(...)` | `GET /api/v1/attendance/overview`, `/history` (`?studentId={wardId}`) | `ROLE_PARENT` | **READY** — Defaults to primary ward if `studentId` omitted |
| **Ward Timetable** | `AcademicApiService.getTimetable(...)` | `GET /api/v1/timetable?studentId={wardId}` | `ROLE_PARENT` | **READY** |
| **Ward Examinations (Read-Only)** | `AcademicApiService.getExams(...)` | `GET /api/v1/exams?studentId={wardId}` | `ROLE_PARENT` | **READY** (`POST /exams/{id}/confirm` strictly returns `403 ROLE_FORBIDDEN` for `PARENT`) |
| **Ward Results** | *(Phase 4/6 Android UI wiring)* | `GET /api/v1/results?studentId={wardId}`, `/results/semesters/{id}` | `ROLE_PARENT` | **READY** |
| **Ward Notices & Attachment Download** | `AcademicApiService.getNotices(...)`, `markNoticeRead(...)`, `downloadAuthorizedFile(...)` | `GET /api/v1/notices?studentId={wardId}`, `POST /{id}/read`, `GET /{id}/attachment` | `ROLE_PARENT` | **READY** — Per-user read status |
| **Ward Study Materials & Download** | `AcademicApiService.getStudyMaterials(...)`, `downloadAuthorizedFile(...)` | `GET /api/v1/materials?studentId={wardId}`, `GET /{id}/download` | `ROLE_PARENT` | **READY** |
| **Parent Notification Inbox & FCM** | `getNotifications()`, `markNotificationRead(id)`, `registerFcmToken(...)` | `GET /api/v1/notifications`, `POST /{id}/read`, `POST /fcm-token` | `Bearer` | **READY** |

---

## 2. Parent Ward Ownership & Multi-Tenant Isolation Rules

1. **Mapping Verification**: Every parent-ward lookup queries `student_parent_mappings` where `parent_id = authenticatedParent.id AND active = true`.
2. **Cross-College & Inactive Guard**: `student.college.id == parent.college.id`, `student.college.active == true`, and `student.user.active == true`.
3. **Unauthorized Ward Rejection**: Requesting an unlinked, deactivated, or cross-college `studentId`/`wardId` on `/api/v1/parent/**`, `/api/v1/attendance/**`, `/api/v1/timetable`, `/api/v1/exams`, `/api/v1/results`, `/api/v1/notices`, or `/api/v1/materials` returns **`403 ROLE_FORBIDDEN`**.
4. **Mutation Boundary**: Parents cannot edit student profiles (`canEditContactDetails = false`) and cannot confirm exams (`POST /api/v1/exams/{examId}/confirm` -> `403 ROLE_FORBIDDEN`).
