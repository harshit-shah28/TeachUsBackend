# Teach Us Backend – Phase 2 Release Readiness Report

**Assessment Date**: 2026-12-11  
**Service**: `TeachUsBackend` (`com.teachus:teachus-backend:0.0.1-SNAPSHOT`)  
**Scope**: Phase 2 Backend Stabilization, Security & Configuration Audit, and Android APK Integration Readiness

---

## 1. Build, Test & Live Runtime Verification

| Verification Check | Result | Verified Evidence |
|---|---|---|
| **Maven Clean Test (`.\mvnw.cmd clean test`)** | **PASS** | 34/34 tests passed across 7 test classes (0 failures, 0 errors, 0 skipped) |
| **Maven Package (`.\mvnw.cmd verify`)** | **PASS** | 34/34 tests passed; `target/teachus-backend-0.0.1-SNAPSHOT.jar` built |
| **Live Process Restart on Port 8080** | **PASS** | Stopped pre-fix `TeachUsBackendApplication` (old PID `27308`) safely; launched updated JAR cleanly (`dev` profile, ephemeral 256-bit+ random `JWT_SECRET`) |
| **Actuator Health (`GET /actuator/health`)** | **PASS** | HTTP `200`, `{"groups":["liveness","readiness"],"status":"UP"}` |
| **Swagger / OpenAPI (`/swagger-ui.html`, `/swagger-ui/index.html`, `/v3/api-docs`)** | **PASS** | `/swagger-ui.html` -> `302` to `/swagger-ui/index.html` (`200`); `/v3/api-docs` -> `200`, 17 paths / 19 operations documented |
| **Live BUG-01 Regression Check (`POST /api/v1/auth/login` with `text/plain`)** | **PASS** | HTTP `415` `{"success":false,"message":"Unsupported content type. Use application/json.","errorCode":"BAD_REQUEST",...}` |
| **Live Auth Guard (`GET /api/v1/auth/me` unauthenticated)** | **PASS** | HTTP `401` (`SESSION_EXPIRED`) |
| **Live CORS Check (`OPTIONS /api/v1/auth/login` with `Origin: http://10.0.2.2:8080`)** | **PASS** | `Access-Control-Allow-Origin: http://10.0.2.2:8080`, `Allow-Methods: GET,POST,PUT,PATCH,DELETE,OPTIONS` |
| **MariaDB & Flyway (`teachus_db`)** | **PASS** | Connected to MariaDB `10.4.32`; `flyway_schema_history` rank 1 (`version=1`, `initial schema`, `success=1`); 6 seeded users (2 Student, 2 Parent, 1 Faculty, 1 Admin) and 2 active ward mappings preserved |

---

## 2. Code Fix Verification (All 9 Bugs Confirmed in Source)

| ID | Summary | Status |
|---|---|---|
| **BUG-01** | `GlobalExceptionHandler` handles `HttpMediaTypeNotSupportedException` (415), `HttpMediaTypeNotAcceptableException` (406), `NoResourceFoundException`/`NoHandlerFoundException` (404), and binding errors (400) | Verified in source, `MockMvc`, and live `localhost:8080` |
| **BUG-02** | `AuthService.login` verifies BCrypt password before status/lock/role checks (no enumeration) and tracks brute-force across both raw identifier and canonical username | Verified in source & tests |
| **BUG-03** | `AuthService.refresh` checks `accountLocked` & `college.active`; `TeachUsUserDetails.isEnabled()` checks `collegeActive`; `JwtAuthenticationFilter` handles `UsernameNotFoundException` -> `401` | Verified in source & tests |
| **BUG-04** | `AuthService` invalidates prior active OTPs on resend, blocks `verifiedAt != null` replay, and checks `active` & `college.active` on reset | Verified in source & tests |
| **BUG-05** | `ParentPortalService` enforces `isMappingAccessible` (same `college.id`, college active, student active) | Verified in source & tests |
| **BUG-06** | `PortalDtos.UpdateProfileRequest` validates phone regex (`^$\|^[0-9+\-()\s]{7,32}$`); blank `alternatePhone` clears to `null` | Verified in source & tests |
| **BUG-07** | `AuthService.changePassword` rejects reusing current password (`400 VALIDATION_ERROR`) | Verified in source & tests |
| **BUG-08** | `AuthService.login` clears persisted `accountLocked` & `lockedUntil` once lock expires | Verified in source & tests |
| **BUG-09** *(found during Task 1 audit)* | `AuthService.issueTokensForUser` & `AuthService.getCurrentUser` now apply the same `isMappingAccessible` ward filter as `ParentPortalService` so inactive or cross-college wards are never returned on `/auth/login`, `/auth/refresh`, or `/auth/me` | Fixed, added test assertions, & verified in 34/34 suite |

---

## 3. Security & Configuration Checklist

| Area | Current Implementation | Status | Production Requirement |
|---|---|---|---|
| **JWT Secret Validation** | `JwtProperties` enforces non-blank `JWT_SECRET` and >= 256-bit (32-byte) key length at startup (`@PostConstruct`) | **PASS** | Provide unique high-entropy 48+ byte Base64 secret via secrets manager / env var |
| **Environment Variable Hygiene** | `JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DEV_SEED_PASSWORD`, `CORS_ALLOWED_ORIGINS` externalized | **PASS** | Never commit `.env`; `.gitignore` excludes `.env`, `.env.*`, `application-local*.yml`, `*.jks`, `*.p12`, `*.log` |
| **Password Hashing** | `BCryptPasswordEncoder(12)` (`$2a$12$...`) | **PASS** | Compliant |
| **CORS** | Explicit allowed origins (`http://localhost:3000,http://10.0.2.2:8080` default), allowed headers (`Authorization`, `Content-Type`, `X-User-Role`, `X-Active-Ward-Id`) | **PASS** | Restrict `CORS_ALLOWED_ORIGINS` to production web/admin origins |
| **Error Responses & Logging** | `server.error.include-stacktrace=never`, `include-message=never`, `spring.jpa.show-sql=false`; no secrets/OTPs logged | **PASS** | Compliant |
| **Swagger / OpenAPI Exposure** | Enabled by default in `application.yml` (`springdoc` warns on startup) | **ACTION FOR PROD** | Create `application-prod.yml` setting `springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false` |
| **OTP Delivery (`OtpDispatcher`)** | `LoggingOtpDispatcher` logs only masked email (`s***1@teachus.edu`) — no external delivery | **ACTION FOR PROD** | Implement SMTP/SES/SMS `OtpDispatcher` + per-IP rate limiting on `/auth/forgot-password` |
| **Database Credentials** | `application-dev.yml` uses local XAMPP `root` with empty password (`dev` profile only) | **ACTION FOR PROD** | Use `prod` profile with dedicated least-privilege MySQL user, strong password, and TLS |
| **Git Repository Cleanliness** | Checked `git status --short` & `.gitignore`: no real secrets, keystores, or `.env` present (only placeholder `.env.example`) | **PASS** | Keep `.env` untracked |
| **Token Table Housekeeping** | `revoked_tokens`, `refresh_tokens`, and `password_reset_tokens` accumulate expired rows | **RECOMMENDED** | Add scheduled `@Scheduled` cleanup job for expired tokens in production |

---

## 4. Portal Readiness Matrix (Go / No-Go)

| Portal / Scope | Readiness Verdict | Details |
|---|---|---|
| **Authentication & Session Engine (All 4 Roles)** | **READY** | Login, refresh rotation/reuse detection, logout revocation, `/me`, forgot/verify/reset OTP, change password, brute-force & lockout controls |
| **Student APK – Auth, Profile, Dashboard Summary & FCM** | **READY FOR INTEGRATION** | 100% DTO & URL parity with `TeachUsStudent` (`AuthApiService`, `StudentApiService`) |
| **Parent APK – Auth, Linked Wards, Ward Switch, Profiles & FCM** | **READY FOR INTEGRATION** | 100% DTO & URL parity with `TeachUsStudent` (`ParentApiService`) + verified cross-college/inactive ward isolation |
| **Student & Parent Academic Modules** *(Attendance, Timetable, Materials, Notices, Exams, Notification Inbox)* | **PHASE 3 PENDING** | Backend endpoints & tables not yet built; `TeachUsStudent` falls back to Room cache / empty states |
| **Faculty & Admin APK** | **NOT READY (PHASE 3 PENDING)** | Auth + `/faculty/status` + `/admin/status` ready; all domain management endpoints documented in `FACULTY_ADMIN_API_GAP_ANALYSIS.md` |
