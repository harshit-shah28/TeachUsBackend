# TeachUsBackend — Production Security Checklist

Audit verified against the actual `TeachUsBackend` codebase for Railway cloud deployment serving the unified **Student + Parent APK**.

---

## 1. Authentication & JWT Security

- [x] **No hardcoded production JWT secret**: `application-prod.yml` reads `${JWT_SECRET:}`.
- [x] **Startup validation for secret strength**: `JwtProperties.validate()` (`@PostConstruct`) throws `IllegalStateException` if `JWT_SECRET` is blank or decodes to fewer than 32 bytes (256 bits).
- [x] **Token type separation**: `JwtService` tags tokens with `type=ACCESS` or `type=REFRESH`; `JwtAuthenticationFilter` accepts only `ACCESS` tokens and rejects `REFRESH` tokens on protected endpoints.
- [x] **Access & refresh revocation**: `JwtAuthenticationFilter` checks `revoked_tokens` by `jti`; logout and password reset/change revoke active tokens and rotate/invalidate refresh tokens (stored as hashes in `refresh_tokens`).
- [x] **Password hashing**: `SecurityConfig` configures `BCryptPasswordEncoder(12)`.
- [x] **Brute-force protection behind Railway proxy**: `LoginAttemptService` tracks failed attempts by identifier + client IP, and `application-prod.yml` sets `server.forward-headers-strategy: framework` so `HttpServletRequest.getRemoteAddr()` resolves the real client IP from Railway's reverse proxy headers.

## 2. Role-Based Access Control (RBAC) & Data Isolation

- [x] **Server-side role enforcement**: Login cannot spoof roles (`expectedRole` is checked against the user's persisted DB role, returning `403 ROLE_FORBIDDEN` on mismatch).
- [x] **Endpoint role isolation** (`SecurityConfig` + `@PreAuthorize`):
  - `/api/v1/student/**` and `POST /api/v1/exams/*/confirm`: `STUDENT` only.
  - `/api/v1/parent/**`: `PARENT` only.
  - `/api/v1/attendance/**`, `/api/v1/timetable/**`, `/api/v1/exams/**`, `/api/v1/results/**`, `/api/v1/notices/**`, `/api/v1/materials/**`: `STUDENT` or `PARENT` only.
  - `/api/v1/faculty/**`: `FACULTY` or `ADMIN`.
  - `/api/v1/admin/**`: `ADMIN` only.
- [x] **Strict ward isolation (`AcademicAccessService` & `ParentPortalService`)**:
  - Students requesting another student's `studentId` receive `403 ROLE_FORBIDDEN`.
  - Parents can access data only for wards explicitly linked in `student_parent_mappings` (`active = true`, same active college, active student user); unlinked `wardId` or `studentId` returns `403 ROLE_FORBIDDEN`.
  - Notification read mutations verify `notification.recipientUser.id == principal.userId`.
  - Study material and notice attachment downloads validate scope/ward authorization and normalize storage paths (`AcademicFileStorageService.resolveSafePath`) to block path traversal (`../`).

## 3. Production Profile & Surface Hardening

- [x] **Swagger / OpenAPI disabled in prod**: `application-prod.yml` sets `springdoc.api-docs.enabled: false` and `springdoc.swagger-ui.enabled: false`.
- [x] **Actuator minimized in prod**: `application-prod.yml` exposes only `health` (`management.endpoints.web.exposure.include: health`) with `show-details: never`, preventing leakage of environment, beans, or database metadata.
- [x] **Error responses sanitized**: `server.error.include-stacktrace: never`, `server.error.include-message: never`, and `GlobalExceptionHandler` returns structured `ApiErrorResponse` JSON without stack traces, SQL errors, or internal class names.
- [x] **CORS restricted**: `application-prod.yml` defaults `teachus.security.cors.allowed-origins` to empty (`${CORS_ALLOWED_ORIGINS:}`) with no wildcard `*` and no `localhost` fallback.
- [x] **Non-root container execution**: `Dockerfile` runs the JAR as dedicated unprivileged user `teachus`.

## 4. Database & SQL Injection Protection

- [x] **Non-destructive schema management**: `spring.jpa.hibernate.ddl-auto: validate` + `spring.flyway.enabled: true` (`baseline-on-migrate: false`).
- [x] **Parameterized JPA/JPQL queries**: Audited all 28 repository interfaces; only 3 custom `@Query` methods exist (`UserRepository`, `RefreshTokenRepository`, `PasswordResetTokenRepository`) and all use named `@Param` bindings (no string concatenation or unsafe native queries).
- [x] **Seed data gated off by default**: `BOOTSTRAP_SEED_ENABLED` defaults to `false`; in `prod`, seeding requires an explicit env flag AND `BOOTSTRAP_SEED_PASSWORD` ≥ 12 characters.

## 5. Known Deferred / Post-Deployment Items

- [ ] **Forgot-password email OTP SMTP**: `LoggingOtpDispatcher` currently logs only the masked destination and does not send emails. Configure an SMTP `OtpDispatcher` implementation before relying on self-service email password resets in production.
- [ ] **Token table housekeeping**: Add a scheduled cleanup job (`@Scheduled`) in a future release to purge expired rows from `revoked_tokens`, `refresh_tokens`, and `password_reset_tokens`.
- [ ] **Live Railway verification**: Pending user approval to push to GitHub and deploy to Railway, then verify `/actuator/health` and live HTTPS endpoints.
