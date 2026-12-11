# Teach Us – Authoritative API Contract Reference (v1)

**Base URL (Emulator)**: `http://10.0.2.2:8080` (Endpoints under `/api/v1/...`)  
**Content-Type**: `application/json` (non-JSON returns `415 BAD_REQUEST`; binary file downloads return `application/pdf` / `image/*` / `application/octet-stream`)  
**Authentication**: `Authorization: Bearer <accessToken>` (HS256 JWT; `ACCESS` type required; `REFRESH` token rejected on protected routes)  
**Verified OpenAPI Spec**: 31 paths (`/v3/api-docs`)

---

## 1. Common Response Wrappers

### Success: `ApiResponse<T>`
```json
{
  "success": true,
  "message": "Human-readable status message",
  "data": {}
}
```

### Error: `ApiErrorResponse`
```json
{
  "success": false,
  "message": "Human-readable error message",
  "errorCode": "VALIDATION_ERROR",
  "timestamp": "2026-12-11T18:18:31Z",
  "fieldErrors": {
    "fieldName": "Validation message"
  }
}
```
(`fieldErrors` is omitted unless `errorCode == "VALIDATION_ERROR"` from bean/constraint validation.)

---

## 2. Authentication Endpoints (`/api/v1/auth`)

### 2.1 `POST /api/v1/auth/login`
- **Auth / Role**: Public
- **Validation**:
  - `username`: `@NotBlank`, `@Size(min = 3, max = 180)` (accepts username or email)
  - `password`: `@NotBlank`, `@Size(min = 6, max = 72)`
  - `expectedRole`: optional (`null`/blank or one of `STUDENT`, `PARENT`, `FACULTY`, `ADMIN`)
- **Request**:
  ```json
  {
    "username": "parent1",
    "password": "<password>",
    "expectedRole": "PARENT"
  }
  ```
- **200 OK**:
  ```json
  {
    "success": true,
    "message": "Login successful.",
    "data": {
      "accessToken": "<jwt>",
      "refreshToken": "<jwt>",
      "expiresInSeconds": 900,
      "userId": "USR-PAR-2001",
      "role": "PARENT",
      "displayName": "Rajesh Sharma",
      "collegeId": "CLG-01",
      "collegeName": "Teach Us Institute of Technology",
      "collegeTimezone": "Asia/Kolkata",
      "dateFormat": "dd MMM yyyy",
      "timeFormat": "hh:mm a",
      "minAttendancePercentage": 75.0,
      "wards": [
        {
          "studentId": "USR-STU-1001",
          "fullName": "Aarav Sharma",
          "avatarUrl": null,
          "enrollmentNumber": "TU2025CSE001",
          "collegeName": "Teach Us Institute of Technology",
          "course": "B.Tech Computer Science",
          "department": "Computer Science and Engineering",
          "semester": "Semester 5",
          "classDivision": "Division A",
          "academicYear": "2025-2026",
          "attendancePercentage": 86.5,
          "minimumAttendancePercentage": 75.0,
          "attendanceShortage": false,
          "todayLecturesCount": 0,
          "unreadNoticesCount": 0,
          "upcomingExamsCount": 0
        }
      ],
      "activeWardId": "USR-STU-1001"
    }
  }
  ```
- **Errors**: `400 VALIDATION_ERROR`, `401 INVALID_CREDENTIALS`, `403 ACCOUNT_DEACTIVATED`, `403 ROLE_FORBIDDEN`, `423 ACCOUNT_LOCKED`, `429 TOO_MANY_REQUESTS`

### 2.2 `POST /api/v1/auth/refresh`
- **Auth / Role**: Public (requires valid non-revoked `REFRESH` JWT)
- **Validation**: `refreshToken`: `@NotBlank`
- **Request**:
  ```json
  { "refreshToken": "<refresh-jwt>" }
  ```
- **200 OK**: Same `ApiResponse<LoginResponse>` structure with newly rotated `accessToken` and `refreshToken`.
- **Errors**: `400 VALIDATION_ERROR`, `401 SESSION_EXPIRED`, `401 TOKEN_REVOKED`, `403 ACCOUNT_DEACTIVATED`, `423 ACCOUNT_LOCKED`

### 2.3 `POST /api/v1/auth/logout`
- **Auth / Role**: `Bearer` (Any authenticated role)
- **Request** (body optional):
  ```json
  { "refreshToken": "<refresh-jwt>" }
  ```
- **200 OK**:
  ```json
  { "success": true, "message": "Logged out successfully.", "data": null }
  ```
- **Errors**: `401 SESSION_EXPIRED`

### 2.4 `POST /api/v1/auth/forgot-password`
- **Auth / Role**: Public
- **Validation**: `identifier`: `@NotBlank @Size(min=3, max=180)`; `role`: optional `@ValidRole`
- **Request**:
  ```json
  { "identifier": "student1@teachus.edu", "role": "STUDENT" }
  ```
- **200 OK** (always returns 200 to prevent account enumeration):
  ```json
  {
    "success": true,
    "message": "If an active account matches, a verification code has been sent.",
    "data": {
      "maskedDestination": "s***1@teachus.edu",
      "verificationToken": "550e8400-e29b-41d4-a716-446655440000",
      "expiresInSeconds": 600
    }
  }
  ```
- **Errors**: `400 VALIDATION_ERROR`

### 2.5 `POST /api/v1/auth/verify-otp`
- **Auth / Role**: Public
- **Validation**: `identifier`: `@NotBlank`; `otp`: `@NotBlank @Pattern(regexp="^[0-9]{6}$")`; `verificationToken`: `@NotBlank`
- **Request**:
  ```json
  {
    "identifier": "student1@teachus.edu",
    "otp": "123456",
    "verificationToken": "550e8400-e29b-41d4-a716-446655440000"
  }
  ```
- **200 OK**:
  ```json
  {
    "success": true,
    "message": "Verification code accepted.",
    "data": { "resetToken": "<uuid>-<uuid>" }
  }
  ```
- **Errors**: `400 VALIDATION_ERROR`, `400 BAD_REQUEST` (invalid/expired/replayed OTP or >=5 attempts)

### 2.6 `POST /api/v1/auth/reset-password`
- **Auth / Role**: Public
- **Validation**: `resetToken`: `@NotBlank`; `newPassword`: `@NotBlank @StrongPassword` (8–72 chars, >=1 letter, >=1 digit)
- **Request**:
  ```json
  { "resetToken": "<uuid>-<uuid>", "newPassword": "NewPass@2026" }
  ```
- **200 OK**:
  ```json
  { "success": true, "message": "Password has been reset successfully.", "data": null }
  ```
- **Errors**: `400 VALIDATION_ERROR`, `400 BAD_REQUEST`, `403 ACCOUNT_DEACTIVATED`

### 2.7 `POST /api/v1/auth/change-password`
- **Auth / Role**: `Bearer` (Any authenticated role)
- **Validation**: `currentPassword`: `@NotBlank`; `newPassword`: `@NotBlank @StrongPassword`
- **Request**:
  ```json
  { "currentPassword": "<old>", "newPassword": "<new>" }
  ```
- **200 OK**:
  ```json
  { "success": true, "message": "Password updated successfully.", "data": null }
  ```
- **Errors**: `400 INVALID_CREDENTIALS` (wrong current password), `400 VALIDATION_ERROR` (weak or same password), `401 SESSION_EXPIRED`

### 2.8 `GET /api/v1/auth/me`
- **Auth / Role**: `Bearer` (Any authenticated role)
- **200 OK**:
  ```json
  {
    "success": true,
    "message": "Current user fetched.",
    "data": {
      "userId": "USR-STU-1001",
      "username": "student1",
      "email": "student1@teachus.edu",
      "displayName": "Aarav Sharma",
      "role": "STUDENT",
      "collegeId": "CLG-01",
      "collegeName": "Teach Us Institute of Technology",
      "collegeTimezone": "Asia/Kolkata",
      "dateFormat": "dd MMM yyyy",
      "timeFormat": "hh:mm a",
      "minAttendancePercentage": 75.0,
      "active": true,
      "wards": [],
      "activeWardId": null,
      "studentProfile": { "...": "StudentProfileDto or null" },
      "parentProfile": null
    }
  }
  ```
- **Errors**: `401 SESSION_EXPIRED`, `404 RESOURCE_NOT_FOUND`

---

## 3. Student Portal Endpoints (`/api/v1/student`)

### 3.1 `GET /api/v1/student/dashboard`
- **Auth / Role**: `Bearer` + `ROLE_STUDENT`
- **200 OK**: `ApiResponse<DashboardSummaryDto>` (`studentProfile` populated, `parentProfile` & `activeWard` are `null`, Phase 3 lists return `[]`).
- **Errors**: `401 SESSION_EXPIRED`, `403 ROLE_FORBIDDEN`, `404 RESOURCE_NOT_FOUND`

### 3.2 `GET /api/v1/student/profile`
- **Auth / Role**: `Bearer` + `ROLE_STUDENT`
- **200 OK**:
  ```json
  {
    "success": true,
    "message": "Student profile loaded.",
    "data": {
      "id": "USR-STU-1001",
      "fullName": "Aarav Sharma",
      "avatarUrl": null,
      "enrollmentNumber": "TU2025CSE001",
      "rollNumber": "CS-501",
      "collegeName": "Teach Us Institute of Technology",
      "course": "B.Tech Computer Science",
      "department": "Computer Science and Engineering",
      "semester": "Semester 5",
      "classDivision": "Division A",
      "academicYear": "2025-2026",
      "email": "student1@teachus.edu",
      "phone": "+91-9876500001",
      "alternatePhone": null,
      "address": "Hostel Block B, Campus Road",
      "dateOfBirth": "2005-04-12",
      "bloodGroup": "O+",
      "guardianName": "Rajesh Sharma",
      "guardianPhone": "+91-9876500011",
      "guardianRelation": "Father",
      "accountStatus": "ACTIVE",
      "username": "student1",
      "canEditContactDetails": true
    }
  }
  ```

### 3.3 `PUT /api/v1/student/profile`
- **Auth / Role**: `Bearer` + `ROLE_STUDENT`
- **Validation (`UpdateProfileRequest`)**:
  - `phone`: optional, `^$|^[0-9+\-()\s]{7,32}$`, max 32
  - `alternatePhone`: optional, `^$|^[0-9+\-()\s]{7,32}$`, max 32 (`""` clears field to `null`)
  - `email`: optional, valid `@Email`, max 180
  - `address`: optional, max 500
- **Request**:
  ```json
  {
    "phone": "+91-9876543210",
    "alternatePhone": "",
    "email": "student1@teachus.edu",
    "address": "Hostel Block B, Room 204"
  }
  ```
- **200 OK**: Updated `ApiResponse<StudentProfileDto>`
- **Errors**: `400 VALIDATION_ERROR`, `401 SESSION_EXPIRED`, `403 ROLE_FORBIDDEN` (if `canEditContactDetails=false`), `409 DUPLICATE_RESOURCE`

---

## 4. Parent Portal Endpoints (`/api/v1/parent`)

### 4.1 `GET /api/v1/parent/dashboard?wardId={wardId}`
- **Auth / Role**: `Bearer` + `ROLE_PARENT`
- **Query Param**: `wardId` (optional; defaults to primary/first authorized ward)
- **200 OK**: `ApiResponse<DashboardSummaryDto>` containing `studentProfile` (`canEditContactDetails=false`), `parentProfile`, `activeWard`, and ward attendance summary.
- **Errors**: `401 SESSION_EXPIRED`, `403 ROLE_FORBIDDEN` (unauthorized/cross-college/inactive ward), `404 RESOURCE_NOT_FOUND`

### 4.2 `GET /api/v1/parent/profile`
- **Auth / Role**: `Bearer` + `ROLE_PARENT`
- **200 OK**:
  ```json
  {
    "success": true,
    "message": "Parent profile loaded.",
    "data": {
      "id": "USR-PAR-2001",
      "fullName": "Rajesh Sharma",
      "email": "parent1@teachus.edu",
      "phone": "+91-9876500011",
      "relation": "Father",
      "occupation": "Civil Engineer",
      "address": "42 Park Avenue, Pune",
      "accountStatus": "ACTIVE",
      "wards": [ { "...": "WardSummaryDto" } ]
    }
  }
  ```

### 4.3 `PUT /api/v1/parent/profile`
- **Auth / Role**: `Bearer` + `ROLE_PARENT`
- **Request**: Same `UpdateProfileRequest` (`phone`, `email`, `address` updated; `alternatePhone` validated if supplied and ignored)
- **200 OK**: Updated `ApiResponse<ParentProfileDto>`
- **Errors**: `400 VALIDATION_ERROR`, `401 SESSION_EXPIRED`, `403 ROLE_FORBIDDEN`, `409 DUPLICATE_RESOURCE`

### 4.4 `GET /api/v1/parent/wards`
- **Auth / Role**: `Bearer` + `ROLE_PARENT`
- **200 OK**: `ApiResponse<List<WardSummaryDto>>` (filtered strictly to active same-college wards)

### 4.5 `GET /api/v1/parent/wards/{wardId}/profile`
- **Auth / Role**: `Bearer` + `ROLE_PARENT`
- **Path Param**: `wardId` (e.g., `USR-STU-1001`)
- **200 OK**: `ApiResponse<StudentProfileDto>` (`canEditContactDetails` is always `false`)
- **Errors**: `401 SESSION_EXPIRED`, `403 ROLE_FORBIDDEN`

---

## 5. Notifications & RBAC Probe Endpoints

### 5.1 `POST /api/v1/notifications/fcm-token`
- **Auth / Role**: `Bearer` (Any authenticated role)
- **Validation**: `token`: `@NotBlank @Size(max=512)`; `platform`: optional `@Size(max=32)` (defaults to `"ANDROID"`, uppercased)
- **Request**:
  ```json
  { "token": "fcm-device-token-value", "platform": "ANDROID" }
  ```
- **200 OK**:
  ```json
  { "success": true, "message": "FCM token registered.", "data": null }
  ```
- **Errors**: `400 VALIDATION_ERROR`, `401 SESSION_EXPIRED`

### 5.2 `GET /api/v1/faculty/status`
- **Auth / Role**: `Bearer` + `ROLE_FACULTY` or `ROLE_ADMIN`
- **200 OK**: `{"success":true,"message":"Faculty access verified.","data":{"userId":"USR-FAC-3001","role":"FACULTY"}}`
- **Errors**: `401 SESSION_EXPIRED`, `403 ROLE_FORBIDDEN`

### 5.3 `GET /api/v1/admin/status`
- **Auth / Role**: `Bearer` + `ROLE_ADMIN`
- **200 OK**: `{"success":true,"message":"Admin access verified.","data":{"userId":"USR-ADM-4001","role":"ADMIN"}}`
- **Errors**: `401 SESSION_EXPIRED`, `403 ROLE_FORBIDDEN`

---

## 6. Phase 3 Academic Endpoints (`ROLE_STUDENT` / `ROLE_PARENT` unless noted)

> **Authorization rule**: `STUDENT` can access only own records (`studentId` omitted or matching own `userId`); `PARENT` must omit `studentId` (defaults to primary ward) or pass an actively linked, same-college `studentId`. Any unauthorized `studentId` returns `403 ROLE_FORBIDDEN`.

### 6.1 Attendance (`/api/v1/attendance`)
- `GET /api/v1/attendance/overview?studentId=&academicYear=&semester=` -> `ApiResponse<AttendanceOverviewDto>`
  - Returns weighted overall/semester percentages (`PRESENT=1.0`, `ON_DUTY=1.0`, `EXCUSED=1.0`, `MEDICAL=1.0`, `LATE=0.5`, `ABSENT=0.0`, `CANCELLED=-1.0` excluded), `policy`, `subjects` (`lecturesNeeded`, `shortage`), `monthlyTrend`, `recentHistory`, `hasShortageAlert`, `shortageMessage`.
- `GET /api/v1/attendance/history?studentId=&subjectId=&month=&year=` -> `ApiResponse<List<AttendanceRecordDto>>`

### 6.2 Timetable (`/api/v1/timetable`)
- `GET /api/v1/timetable?studentId=&date=yyyy-MM-dd&weekOffset=0&subjectId=` -> `ApiResponse<List<TimetableEntryDto>>`
  - Uses exact JSON key `"isChanged"` and `"changeAlertNote"`. Invalid `date` returns `400 BAD_REQUEST`.

### 6.3 Examinations (`/api/v1/exams`)
- `GET /api/v1/exams?studentId=&status=` (`UPCOMING` | `ONGOING` | `COMPLETED` | `ALL`) -> `ApiResponse<List<ExamDto>>`
- `POST /api/v1/exams/{examId}/confirm` (**`ROLE_STUDENT` only**; `PARENT` returns `403 ROLE_FORBIDDEN`)
  - Request (optional): `{"confirmed": true}`
  - 200 OK: Updated `ApiResponse<ExamDto>` with `seatNumber` & `confirmedByStudent`.

### 6.4 Results (`/api/v1/results`)
- `GET /api/v1/results?studentId=&semester=&academicYear=` -> `ApiResponse<StudentResultsDto>`
- `GET /api/v1/results/semesters/{semesterId}?studentId=` -> `ApiResponse<SemesterResultDto>`

### 6.5 Notices (`/api/v1/notices`)
- `GET /api/v1/notices?studentId=&category=&query=&sort=DESC|ASC` -> `ApiResponse<List<NoticeDto>>`
- `POST /api/v1/notices/{noticeId}/read` -> `ApiResponse<Void>` (per-user read tracking)
- `GET /api/v1/notices/{noticeId}/attachment` -> Binary stream (`application/pdf`, `image/*`, etc.) with `Content-Disposition: attachment`

### 6.6 Study Materials (`/api/v1/materials`)
- `GET /api/v1/materials?studentId=&subjectId=&semester=&query=` -> `ApiResponse<List<StudyMaterialDto>>`
  - `semester` field uses numeric string (e.g. `"5"`); query filter accepts both `"5"` and `"Semester 5"`.
  - `downloadEndpoint` is relative: `"materials/{materialId}/download"`.
- `GET /api/v1/materials/{materialId}/download` -> Binary stream (`application/pdf`, etc.)

### 6.7 Notifications (`/api/v1/notifications`)
- `GET /api/v1/notifications` -> `ApiResponse<List<NotificationDto>>` (`Bearer`, scoped to authenticated user)
- `POST /api/v1/notifications/{notificationId}/read` -> `ApiResponse<Void>` (owner-only; cross-user returns `403 ROLE_FORBIDDEN`)

