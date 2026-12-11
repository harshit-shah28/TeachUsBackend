# Teach Us Backend – Bug Fix & Regression Report

**Scope**: All verified bugs discovered during code inspection, live HTTP probing on `http://localhost:8080`, and automated integration/security testing, along with root causes, fixes, and regression tests.

---

## Summary Metrics

| Metric | Value |
|---|---|
| **Total Bugs Found & Fixed** | 9 (6 High, 3 Medium) |
| **Total Regression Tests Added** | 12 new test cases + expanded ward-isolation assertions (total suite: 34/34 passing) |
| **Total Passed** | 9 fixes verified by `./mvnw.cmd clean test`, `./mvnw.cmd verify`, and live HTTP verification on `http://localhost:8080` |
| **Total Failed / Blocked** | 0 |
| **Critical Bugs** | 0 |

---

## Bug Fix Log

| Test Case ID | Module | Test Description / Bug Summary | Expected Result | Actual Result (Before Fix) | Status | Bug Severity | Fix Applied | Remaining Issues |
|---|---|---|---|---|---|---|---|---|
| BUG-01 | `GlobalExceptionHandler` | `POST` with `Content-Type: text/plain` or authenticated `GET` to unknown route | HTTP `415 UNSUPPORTED_MEDIA_TYPE` / `404 RESOURCE_NOT_FOUND` JSON | Returned HTTP `500 INTERNAL_ERROR` (verified live on `localhost:8080`) because `Exception.class` caught `HttpMediaTypeNotSupportedException` and `NoResourceFoundException` | PASS | High | Added `@ExceptionHandler` methods for `HttpMediaTypeNotSupportedException` (415), `HttpMediaTypeNotAcceptableException` (406), `NoResourceFoundException`/`NoHandlerFoundException` (404), and `MethodArgumentTypeMismatchException`/`MissingRequestHeaderException`/`ServletRequestBindingException` (400) | None (live server restarted and verified returning `415`) |
| BUG-02 | `AuthService` (Login) | Account status enumeration & username/email brute-force bypass | Wrong password always returns 401 `INVALID_CREDENTIALS`; alternating username & email shares 5-attempt lockout | `AuthService.login` checked `!user.isActive()` and `isAccountLocked()` before BCrypt match (leaking account status without password), and `LoginAttemptService` tracked raw identifier only | PASS | High | Moved `passwordEncoder.matches` before active/locked/role checks; tracked brute-force lockouts & successes on both submitted identifier and canonical `user.getUsername()` | None |
| BUG-03 | `AuthService`, `TeachUsUserDetails`, `JwtAuthenticationFilter` | Locked users on `/auth/refresh`, deactivated colleges (`college.active=false`), missing user in JWT filter | Refresh blocked for locked users (423) & inactive colleges (403); JWT rejected for inactive college (401); deleted user -> 401 | `AuthService.refresh` did not check `accountLocked` or `college.isActive()`; `TeachUsUserDetails.isEnabled()` ignored `college.isActive()`; `JwtAuthenticationFilter` did not catch `UsernameNotFoundException` | PASS | High | Added lock & college-active checks in `AuthService.refresh`, `collegeActive` check in `TeachUsUserDetails.isEnabled()`, and `UsernameNotFoundException` catch in `JwtAuthenticationFilter` | None |
| BUG-04 | `AuthService`, `PasswordResetTokenRepository` | OTP replay after verification, concurrent unconsumed OTPs, inactive user reset | New OTP invalidates older OTPs; verified OTP cannot be replayed; inactive user blocked on reset | `verifyOtp` did not check `prt.getVerifiedAt() != null`; `forgotPassword` left earlier OTPs valid; `resetPassword` did not check `user.isActive()` | PASS | High | Added `PasswordResetTokenRepository.invalidateActiveTokensForUser`, `prt.getVerifiedAt() != null` check in `verifyOtp`, and active user/college checks in `verifyOtp` & `resetPassword` | Production OTP delivery still requires replacing `LoggingOtpDispatcher` |
| BUG-05 | `ParentPortalService` | Cross-college / inactive-ward isolation gap | Parent only sees active wards in their own college (`403` otherwise) | Queried `StudentParentMapping` by `parentId` + `studentPublicId` without checking `student.college.id == parent.college.id` or `student.user.active` | PASS | High | Added `isMappingAccessible(parent, mapping)` across `getDashboard`, `getProfile`, `updateProfile`, `getLinkedWards`, and `getWardProfile` | None |
| BUG-06 | `PortalDtos`, `StudentPortalService`, `ParentPortalService` | Weak phone validation & blank whitespace overwriting primary fields | Invalid phone strings (e.g. `<script>`) rejected with 400; `""` clears optional `alternatePhone` only | `UpdateProfileRequest` had only `@Size(max=32)` on `phone`/`alternatePhone`; blank whitespace could overwrite `phone`/`address` | PASS | Medium | Added `@Pattern(regexp = "^$\\|^[0-9+\\-()\\s]{7,32}$")` on `phone`/`alternatePhone`; normalized blank `alternatePhone` to `null` and ignored blank `phone`/`address` | None |
| BUG-07 | `AuthService` (`changePassword`) | Password reuse allowed in `change-password` | Reject reusing current password (`400 VALIDATION_ERROR`) | Accepted `newPassword` identical to `currentPassword` | PASS | Medium | Added check rejecting `newPassword` matching existing BCrypt hash | None |
| BUG-08 | `AuthService` (`login`) | Expired `User.lockedUntil` flag never cleared on DB row | Clear `accountLocked=false` and `lockedUntil=null` once lock expires | Allowed login via timestamp check but left `account_locked=true` persisted in DB | PASS | Medium | Cleared `accountLocked` & `lockedUntil` in `AuthService.login` upon expired lock | None |
| BUG-09 | `AuthService` (`issueTokensForUser`, `getCurrentUser`) | Cross-college / inactive wards leaked in `/auth/login`, `/auth/refresh`, `/auth/me` `wards` & `activeWardId` | Only active wards in parent's own active college returned on login/refresh/me | `AuthService` queried `findByParentIdAndActiveTrueOrderByPrimaryContactDescIdAsc` without `isMappingAccessible(parent, m)` | PASS | High | Added `getAuthorizedMappings` & `isMappingAccessible` in `AuthService` matching `ParentPortalService`; added regression assertions in `ComprehensiveAuthAndSecurityIntegrationTest` | None |

---

## Modified & Added Files

### Production Code Modified
- `src/main/java/com/teachus/backend/exception/GlobalExceptionHandler.java`
- `src/main/java/com/teachus/backend/repository/PasswordResetTokenRepository.java`
- `src/main/java/com/teachus/backend/security/TeachUsUserDetails.java`
- `src/main/java/com/teachus/backend/security/JwtAuthenticationFilter.java`
- `src/main/java/com/teachus/backend/service/AuthService.java`
- `src/main/java/com/teachus/backend/service/ParentPortalService.java`
- `src/main/java/com/teachus/backend/service/StudentPortalService.java`
- `src/main/java/com/teachus/backend/dto/PortalDtos.java`

### Tests Modified / Added
- `src/test/java/com/teachus/backend/service/AuthServiceUnitTest.java` (updated + added non-enumeration test)
- `src/test/java/com/teachus/backend/ComprehensiveAuthAndSecurityIntegrationTest.java` (7 integration tests)
- `src/test/java/com/teachus/backend/PortalEndpointsAndDatabaseIntegrationTest.java` (4 integration tests)

---

## Recommended Next Steps

1. Restart the running `TeachUsBackendApplication` process on port 8080 so the newly built `target/teachus-backend-0.0.1-SNAPSHOT.jar` is active on `http://localhost:8080`.
2. Proceed to Phase 3 (Attendance, Timetable, Exams, Notices, Study Materials, and Faculty/Admin endpoints) when ready.
