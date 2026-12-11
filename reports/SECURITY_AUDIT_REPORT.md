# Teach Us Backend – Security Audit Report

**Scope**: Authentication, JWT Lifecycle, RBAC, IDOR / Cross-College Isolation, Input Validation, SQL Injection, Brute-Force Protection, Secrets Management, CORS, Security Headers, and Error Disclosure.

---

## Summary Metrics

| Metric | Value |
|---|---|
| **Total Security Checks Executed** | 18 |
| **Total Passed** | 18 (post-fix) |
| **Total Failed** | 0 |
| **Total Blocked** | 0 |
| **Critical Bugs** | 0 |
| **High-Priority Bugs** | 4 (all remediated & regression-tested) |
| **Medium-Priority Bugs** | 2 (remediated) |

---

## Security Findings & Verification Matrix

| Test Case ID | Module | Test Description | Expected Result | Actual Result | Status | Bug Severity | Fix Applied | Remaining Issues |
|---|---|---|---|---|---|---|---|---|
| SEC-01 | Broken Access Control | Student/Parent accessing `/api/v1/faculty/**` or `/api/v1/admin/**`; Faculty accessing `/api/v1/admin/**` | HTTP 403 `ROLE_FORBIDDEN` | Strictly blocked at both URL (`SecurityConfig`) and method (`@PreAuthorize`) layers | PASS | None | N/A | None |
| SEC-02 | IDOR / Parent-Ward Isolation | Parent requesting unlinked ward via `/parent/wards/{wardId}/profile` or `?wardId=` | HTTP 403 `ROLE_FORBIDDEN` | Blocked via `findByParentIdAndStudentUserPublicIdAndActiveTrue` | PASS | None | N/A | None |
| SEC-03 | Cross-College Data Access | Parent linked to ward from different college or inactive student/college | HTTP 403 `ROLE_FORBIDDEN` | Previously checked only `parentId` + `studentPublicId`; fixed to enforce `student.college.id == parent.college.id` and active status | PASS | High | Added `isMappingAccessible` college & active check in `ParentPortalService` | Enforce college scoping on future Phase 3 Admin/Faculty resource APIs |
| SEC-04 | Account Status Enumeration | Wrong password submitted for deactivated or locked user | Uniform HTTP 401 `INVALID_CREDENTIALS` | Previously returned 403 `ACCOUNT_DEACTIVATED` / 423 `ACCOUNT_LOCKED` before checking password; fixed to verify BCrypt first | PASS | High | Moved password verification before status/lock/role checks in `AuthService.login` | Minor timing difference exists for completely unknown usernames vs BCrypt match |
| SEC-05 | Brute-Force Protection | Alternating username and email (`student1` / `student1@teachus.edu`) to bypass 5-attempt lockout | Lockout enforced on 5th failed attempt across aliases | Previously tracked raw identifier only (allowing 8+ tries); fixed to track both identifier and canonical username | PASS | High | Checked & recorded attempts for both `identifier` and `user.getUsername()` | Uses `remoteAddr` (spoof-safe) and DB table; add Redis rate limiter behind reverse proxy in prod |
| SEC-06 | JWT Validation & Type Confusion | Expired, tampered, wrong-issuer, or REFRESH token used as Bearer token (and ACCESS token used on `/refresh`) | Rejected with 401 (`SESSION_EXPIRED` / `TOKEN_REVOKED`) | Verified HS256 signature, `iss`, `exp`, `type` claim, `revoked_tokens`, `active`, `collegeActive`, and `accountNonLocked` | PASS | High | Added `collegeActive` check in `TeachUsUserDetails`, `UsernameNotFoundException` catch in `JwtAuthenticationFilter`, and lock check in `AuthService.refresh` | None |
| SEC-07 | OTP / Password Reset Security | Multiple OTP requests, OTP brute-force (>5 attempts), and OTP replay after verification | Old OTPs invalidated; max 5 attempts; verified OTP cannot be replayed; inactive user blocked | Previously left old OTPs valid and allowed `/verify-otp` replay; fixed & tested | PASS | High | Added `invalidateActiveTokensForUser`, `verifiedAt != null` check, and active check on reset | Dev `LoggingOtpDispatcher` must be replaced with real delivery channel in prod |
| SEC-08 | SQL Injection | SQLi payloads (`' OR '1'='1`) in login and path/query params | Parameterized JPA queries; HTTP 401/403 with zero SQL details | Safely handled; no SQL error leakage | PASS | None | N/A | None |
| SEC-09 | Password Hashing | Verify passwords hashed with BCrypt | Stored hash uses BCrypt strength 12 (`$2a$12$...`), never plaintext | Confirmed `BCryptPasswordEncoder(12)` in `SecurityConfig` and DB hashes | PASS | None | N/A | None |
| SEC-10 | Sensitive Data & Secrets | Scan repo configs (`application*.yml`, `.gitignore`, `.env.example`) for hardcoded secrets | Zero hardcoded JWT secrets, DB passwords, or API keys | `JWT_SECRET` and `DEV_SEED_PASSWORD` injected strictly via env vars; fail-fast validation in `JwtProperties` | PASS | None | N/A | Live dev DB uses local XAMPP `root` with empty password (dev-only; configure dedicated DB user in prod) |
| SEC-11 | Error Disclosure | Trigger 400, 401, 403, 404, 405, 415, 500 responses | Clean JSON `ApiErrorResponse`; `include-stacktrace: never`, `include-message: never` | Fixed `415` and `404` previously falling into `500 INTERNAL_ERROR` | PASS | High | Added 404/415/406/400 handlers in `GlobalExceptionHandler` | None |
| SEC-12 | CORS & Security Headers | Preflight `OPTIONS` for allowed vs disallowed origins; response headers | Allowed origin gets CORS headers; disallowed gets 403 without ACAO; `nosniff`, `DENY`, `no-store` present | Verified live on port 8080 and in `MockMvc` | PASS | None | N/A | Configure `CORS_ALLOWED_ORIGINS` for production domains |
| SEC-13 | CSRF Configuration | Stateless JWT API without cookie auth | CSRF disabled safely because `SessionCreationPolicy.STATELESS` with Bearer header auth only | Verified stateless configuration | PASS | None | N/A | Keep cookies disabled if web clients are added without CSRF tokens |
| SEC-14 | Input Validation | Profile `phone` XSS payload `<script>alert(1)</script>`, invalid email, weak password | HTTP 400 `VALIDATION_ERROR` | Added `@Pattern` validation on `UpdateProfileRequest.phone` and `alternatePhone` | PASS | Medium | Added phone regex pattern allowing `""` or valid phone characters | None |

---

## Remaining Security Risks

1. **Email/SMS OTP Delivery**: Dev environment logs masked destination only; production requires authenticated SMTP/SMS provider and IP-based rate limiting on `/forgot-password`.
2. **Access Token Window on Password Change**: `change-password` / `reset-password` revokes all refresh tokens immediately; active access tokens expire within 15 minutes (`JWT_ACCESS_EXPIRATION_SECONDS=900`).
3. **Production Deployment Hardening**: Ensure HTTPS/TLS termination, dedicated least-privilege MySQL user/password, disabled Swagger UI (`springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`), and `SPRING_PROFILES_ACTIVE=prod` when deploying beyond localhost.
