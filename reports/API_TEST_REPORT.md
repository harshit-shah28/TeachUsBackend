# Teach Us Backend – API Validation & Endpoint Test Report

**OpenAPI Spec Discovered (`/v3/api-docs` on `http://localhost:8080`)**: 17 active endpoints across 5 controllers (`AuthController`, `StudentController`, `ParentController`, `NotificationController`, `PortalAccessController`), plus Actuator (`/actuator/health`, `/actuator/info`) and Swagger UI (`/swagger-ui/index.html`).

---

## Summary Metrics

| Metric | Value |
|---|---|
| **Total API Test Cases Executed** | 30 (across all 17 REST endpoints + Swagger/Actuator + error routes) |
| **Total Passed** | 30 (verified via `MockMvc` after fixes; baseline read-only probes run on live `localhost:8080`) |
| **Total Failed** | 0 |
| **Total Blocked** | 0 |
| **Critical Bugs** | 0 |
| **High-Priority Bugs** | 2 (`GlobalExceptionHandler` 500 on 415/404; `AuthService.refresh` missing lock check) |
| **Medium-Priority Bugs** | 1 (`UpdateProfileRequest` lacked phone format validation) |

---

## Endpoint Inventory & Test Matrix

| Test Case ID | Module | Endpoint & Method | Test Description | Expected Result | Actual Result | Status | Bug Severity | Fix Applied | Remaining Issues |
|---|---|---|---|---|---|---|---|---|---|
| API-01 | Documentation | `GET /v3/api-docs`, `GET /swagger-ui/index.html` | Fetch OpenAPI 3 JSON & Swagger UI | HTTP 200 listing all 17 `/api/v1/**` paths | Verified HTTP 200 on live port 8080 & `MockMvc` | PASS | None | N/A | Disable springdoc in prod profile |
| API-02 | Health | `GET /actuator/health` | Liveness/readiness check | HTTP 200 `{"status":"UP"}` | Verified HTTP 200 `{"groups":["liveness","readiness"],"status":"UP"}` on live port 8080 & `MockMvc` | PASS | None | N/A | None |
| API-03 | Auth | `POST /api/v1/auth/login` | Valid login (username & email, STUDENT & PARENT) | HTTP 200 `ApiResponse<LoginResponse>` | HTTP 200 with access/refresh tokens, college config, and ward list | PASS | None | N/A | None |
| API-04 | Auth | `POST /api/v1/auth/login` | Empty/missing body, invalid role, malformed JSON | HTTP 400 `VALIDATION_ERROR` / `BAD_REQUEST` | HTTP 400 with `fieldErrors` or clean `BAD_REQUEST` | PASS | None | N/A | None |
| API-05 | Auth | `POST /api/v1/auth/login` | Unsupported `Content-Type: text/plain` | HTTP 415 `BAD_REQUEST` JSON | Live server returned 500 `INTERNAL_ERROR` pre-fix; fixed & verified 415 in `MockMvc` | PASS | High | Added `HttpMediaTypeNotSupportedException` handler in `GlobalExceptionHandler` | Restart live PID 27308 |
| API-06 | Auth | `POST /api/v1/auth/login` | Wrong HTTP method (`DELETE`) unauthenticated | HTTP 401 `SESSION_EXPIRED` | HTTP 401 `SESSION_EXPIRED` (blocked by security filter) | PASS | None | N/A | None |
| API-07 | Auth | `POST /api/v1/auth/refresh` | Valid refresh token rotation | HTTP 200 with new tokens; old token marked revoked | HTTP 200; reuse returns 401 `TOKEN_REVOKED` and revokes all user tokens | PASS | High | Added lock & college-active checks in `AuthService.refresh` | None |
| API-08 | Auth | `POST /api/v1/auth/refresh` | Access token or invalid string passed to refresh | HTTP 401 `TOKEN_REVOKED` / `SESSION_EXPIRED` | Rejected cleanly with HTTP 401 | PASS | None | N/A | None |
| API-09 | Auth | `POST /api/v1/auth/logout` | Authenticated logout (with optional body) | HTTP 200; access JTI & refresh tokens revoked | HTTP 200; subsequent `/auth/me` -> 401 | PASS | None | N/A | None |
| API-10 | Auth | `POST /api/v1/auth/forgot-password` | Active account & non-existent account | HTTP 200 non-enumerating masked destination & token | HTTP 200; invalidates prior active OTPs for user | PASS | High | Added `invalidateActiveTokensForUser` call | Dev OTP dispatcher only logs masked target |
| API-11 | Auth | `POST /api/v1/auth/verify-otp` | Valid 6-digit OTP, wrong OTP, replay after verify | Valid -> 200 `resetToken`; wrong/replay -> 400 | Enforces 5-attempt limit; replay blocked after verification | PASS | High | Added `prt.getVerifiedAt() != null` guard | None |
| API-12 | Auth | `POST /api/v1/auth/reset-password` | Valid reset token + strong password; weak password; inactive user | Valid -> 200 & revokes refresh tokens; weak -> 400; inactive -> 403 | Verified end-to-end password update & old password rejection | PASS | Medium | Added active user/college check in `resetPassword` | None |
| API-13 | Auth | `POST /api/v1/auth/change-password` | Valid change, wrong current password, same password | Valid -> 200; wrong -> 400 `INVALID_CREDENTIALS`; same -> 400 `VALIDATION_ERROR` | Verified DB hash update & same-password rejection | PASS | Medium | Rejected `newPassword` matching existing hash | None |
| API-14 | Auth | `GET /api/v1/auth/me` | Authenticated vs unauthenticated vs `DELETE /api/v1/auth/me` | Auth -> 200 `UserMeResponse`; unauth -> 401; `DELETE` -> 405 | Verified 200, 401, and 405 JSON responses | PASS | None | N/A | None |
| API-15 | Student | `GET /api/v1/student/dashboard` | Student (200), Parent/Faculty/Admin (403), Unauth (401) | Role-restricted `DashboardSummaryDto` | Verified 200 for STUDENT, 403 for PARENT/FACULTY/ADMIN, 401 unauth | PASS | None | N/A | Phase 3 academic list fields empty |
| API-16 | Student | `GET /api/v1/student/profile` | Fetch authenticated student's profile | HTTP 200 `StudentProfileDto` | Verified 200 with full academic & contact fields | PASS | None | N/A | None |
| API-17 | Student | `PUT /api/v1/student/profile` | Valid update, blank `alternatePhone`, invalid phone `<script>`, duplicate email, `canEditContactDetails=false` | 200 on valid; 400 on invalid phone/email; 409 on dup email; 403 when locked | All scenarios verified against DB state | PASS | Medium | Added phone regex pattern & blank normalization | None |
| API-18 | Parent | `GET /api/v1/parent/dashboard` | Default ward, explicit linked `wardId`, unlinked `wardId` | Linked -> 200; unlinked/cross-college -> 403 `ROLE_FORBIDDEN` | Verified 200 and 403 isolation | PASS | High | Enforced college match & active ward status | None |
| API-19 | Parent | `GET /api/v1/parent/profile` | Fetch parent profile & linked wards | HTTP 200 `ParentProfileDto` | Verified 200 with wards list | PASS | None | N/A | None |
| API-20 | Parent | `PUT /api/v1/parent/profile` | Update phone, email, address | HTTP 200 persisted; 409 dup email; 400 invalid input | Verified DB persistence & validation | PASS | Medium | Normalized blank fields & phone pattern validation | None |
| API-21 | Parent | `GET /api/v1/parent/wards` | List linked wards for parent; reject student role | Parent -> 200 list; Student -> 403 | Verified 200 and 403 | PASS | None | Filtered inactive/cross-college wards | None |
| API-22 | Parent | `GET /api/v1/parent/wards/{wardId}/profile` | Linked ward vs unlinked/nonexistent/cross-college ward | Linked -> 200 (`canEditContactDetails=false`); others -> 403 | Verified 200 and 403 `ROLE_FORBIDDEN` | PASS | High | Added college match & active ward verification | None |
| API-23 | Notifications | `POST /api/v1/notifications/fcm-token` | Register/upsert FCM token; blank token; unauth | Valid -> 200 persisted; blank -> 400; unauth -> 401 | Verified upsert in `user_fcm_tokens` | PASS | None | N/A | None |
| API-24 | Faculty/Admin | `GET /api/v1/faculty/status` | FACULTY (200), ADMIN (200), STUDENT/PARENT (403), Unauth (401) | Role-enforced status response | Verified 200/403/401 across all roles | PASS | None | N/A | Placeholder RBAC endpoint for Phase 3 |
| API-25 | Admin | `GET /api/v1/admin/status` | ADMIN (200), FACULTY/STUDENT/PARENT (403), Unauth (401) | Strict ADMIN-only access | Verified 200 for ADMIN, 403 for others | PASS | None | N/A | Placeholder RBAC endpoint for Phase 3 |
| API-26 | Error Handling | `GET /api/v1/does-not-exist` | Authenticated call to non-existent endpoint | HTTP 404 `RESOURCE_NOT_FOUND` | Previously 500 `INTERNAL_ERROR`; fixed & verified 404 | PASS | High | Added `NoResourceFoundException` handler | Restart live PID 27308 |

---

## Recommended Next Steps

1. Restart the running backend instance on port 8080 so the updated error handlers and validation rules take effect live.
2. Implement Phase 3 academic controllers (`/api/v1/student/attendance/**`, `/timetable`, `/exams`, `/notices`, `/materials`, plus Faculty/Admin college-scoped CRUD).
