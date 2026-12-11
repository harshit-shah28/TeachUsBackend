# Teach Us – Android API Integration Guide

**Target Clients**:
1. `TeachUsStudent` (Student & Parent APK — Java, Retrofit 2 + OkHttp 4 + Gson)
2. Future Faculty & Admin APK (Java, Retrofit 2 + OkHttp 4 + Gson)

**Backend**: `TeachUsBackend` (Spring Boot 4.0.10, Spring Security + JJWT 0.13.0, MariaDB/MySQL)  
**API Prefix**: `/api/v1/`

---

## 1. Environment & Base URL Configuration

| Environment | Base URL | Transport | Android Configuration |
|---|---|---|---|
| **Android Emulator** | `http://10.0.2.2:8080/api/v1/` | HTTP (dev only) | Default `BuildConfig.API_BASE_URL` in `TeachUsStudent/app/build.gradle.kts`; allowed by `network_security_config.xml` |
| **USB Physical Device (`adb reverse`)** | `http://127.0.0.1:8080/api/v1/` | HTTP (dev only) | Run `adb reverse tcp:8080 tcp:8080` and set base URL via `SessionManager.setBaseUrl(...)` |
| **Physical Device on Same LAN** | `http://<HOST_LAN_IP>:8080/api/v1/` | HTTP (debug only) | Add host IP to debug `network_security_config.xml` and open Windows Firewall TCP `8080` |
| **Staging / Production** | `https://api.teachus.example.com/api/v1/` | HTTPS (TLS 1.2+) | `cleartextTrafficPermitted="false"` enforced globally via `<base-config>` |

> **Trailing Slash Rule**: Retrofit requires the base URL to end with `/`. `RetrofitClient` normalizes this automatically before building the Retrofit instance.

---

## 2. Standard Response & Error Envelopes

### Success Envelope (`ApiResponse<T>`)
```json
{
  "success": true,
  "message": "Operation description",
  "data": {}
}
```
For `Void` endpoints (`logout`, `reset-password`, `change-password`, `fcm-token`), `data` is `null`.

### Error Envelope (`ApiErrorResponse`)
```json
{
  "success": false,
  "message": "Human-readable message",
  "errorCode": "INVALID_CREDENTIALS",
  "timestamp": "2026-12-11T18:18:31Z",
  "fieldErrors": {
    "phone": "Phone number must contain 7 to 32 valid phone characters."
  }
}
```
- `fieldErrors` is only present on `400 VALIDATION_ERROR` responses (`@JsonInclude(NON_NULL)`).
- Never display stack traces or raw exceptions; `server.error.include-stacktrace=never` is enforced on the backend.

### Error Code Handling Matrix for Android

| HTTP | `errorCode` | Meaning | Required Android Client Action |
|---|---|---|---|
| `400` | `VALIDATION_ERROR` | DTO Bean Validation / same-password failure | Show `message` and map `fieldErrors` to `TextInputLayout.setError(...)` |
| `400` | `BAD_REQUEST` | Malformed JSON, invalid/expired/replayed OTP, invalid reset token | Show `message` inline; prompt user to re-enter or request a new OTP |
| `401` | `INVALID_CREDENTIALS` | Wrong username/email or password on login (`change-password` returns `400 INVALID_CREDENTIALS`) | Show inline error; do **not** trigger token refresh |
| `401` | `SESSION_EXPIRED` | Missing/expired/revoked access JWT or expired refresh token | OkHttp `TokenAuthenticator` attempts one refresh; if that fails, clear tokens & navigate to `SessionExpiredFragment` / Login |
| `401` | `TOKEN_REVOKED` | Refresh token reuse detected or wrong token type submitted to `/auth/refresh` | Backend revokes all active refresh tokens; Android must immediately clear session & require fresh login |
| `403` | `ACCOUNT_DEACTIVATED` | User or College `active=false` | Clear session and show administrator contact message |
| `403` | `ROLE_FORBIDDEN` | Portal role mismatch, unauthorized ward, disabled contact edit, or Faculty/Admin endpoint access | Block navigation/action; show permission error |
| `404` | `RESOURCE_NOT_FOUND` | Unknown endpoint or missing profile record | Show safe fallback error state |
| `409` | `DUPLICATE_RESOURCE` | Email already linked to another user (`PUT /profile`) | Display duplicate email error on email input |
| `415` | `BAD_REQUEST` | Non-`application/json` request body | Ensure Retrofit Gson converter is used |
| `423` | `ACCOUNT_LOCKED` | User account locked by administrator (`account_locked=true`) | Block login / refresh; show lock message |
| `429` | `TOO_MANY_REQUESTS` | 5+ failed login attempts across username/email + IP within 15 min | Disable submit temporarily / display cooldown message |

---

## 3. Retrofit + OkHttp Architecture

### 3.1 Token Storage (`SecureTokenStorage`)
- Store `accessToken` (15-min TTL = `900s`) and `refreshToken` (7-day TTL = `604800s`) encrypted via **Android Keystore (`AES/GCM/NoPadding`, 256-bit)** in `SecureTokenStorage`.
- Store non-sensitive metadata (`userId`, `role`, `displayName`, `collegeId`, `collegeName`, `activeWardId`, `collegeTimezone`, `dateFormat`, `timeFormat`, `minAttendancePercentage`) in `SessionManager`.
- **Never** embed JWT signing keys, database passwords, or seed passwords inside the APK or `BuildConfig`.

### 3.2 Request Interceptor (`AuthInterceptor`)
1. Skip attaching `Authorization` header on public auth endpoints:
   - `/api/v1/auth/login`
   - `/api/v1/auth/refresh`
   - `/api/v1/auth/forgot-password`
   - `/api/v1/auth/verify-otp`
   - `/api/v1/auth/reset-password`
2. For all other requests attach:
   - `Authorization: Bearer <accessToken>`
   - `X-User-Role: <STUDENT|PARENT>` (optional context header allowed by CORS)
   - `X-Active-Ward-Id: <wardPublicId>` (when parent has an active ward selected)

### 3.3 Thread-Safe Token Refresh (`TokenAuthenticator`)
1. Ignore `401` on `/auth/login` and `/auth/refresh`.
2. Cap retries (`responseCount >= 2` -> `sessionManager.notifySessionExpired()`).
3. Synchronize on `refreshLock` so concurrent `401` responses trigger **only one** `/auth/refresh` call (critical because the backend implements **strict single-use refresh token rotation**: reusing a rotated refresh token triggers `401 TOKEN_REVOKED` and revokes **all** sessions for that user!).
4. Use a bare OkHttp/Retrofit client (without `AuthInterceptor`/`TokenAuthenticator`) to call `POST /api/v1/auth/refresh`.
5. Save both `data.accessToken` **and** the newly rotated `data.refreshToken` before retrying the original request.
6. Note: `TokenAuthenticator` catches `401` only; `403`, `423`, and `429` do not invoke `Authenticator`.

### 3.4 Recommended Client Enhancement (`ErrorResponseParser`)
Currently `TeachUsStudent`'s `ErrorResponseParser` parses `message` and `errorCode` from `ApiErrorResponse`. Extending `ApiResponse` or a dedicated `ApiErrorDto` with `@SerializedName("fieldErrors") Map<String, String> fieldErrors` allows forms (`LoginFragment`, `StudentProfileFragment`, `ParentProfileFragment`, `ResetPasswordFragment`) to highlight exact field-level validation failures.

---

## 4. All 10 Authentication & Session Flows (Java Retrofit Ready)

| # | Flow | Endpoint | Notes for Android Implementation |
|---|---|---|---|
| 1 | **Login** | `POST /api/v1/auth/login` | Send `username`, `password`, `expectedRole` (`STUDENT` or `PARENT`). Verify `data.role` matches Student/Parent APK (`UserRole.UNKNOWN` must be rejected client-side too). Save tokens, session metadata, and `activeWardId` (`wards.get(0).studentId` if present). |
| 2 | **Refresh Token** | `POST /api/v1/auth/refresh` | Handled automatically in `TokenAuthenticator` on `401`. Always persist the returned rotated `refreshToken`. |
| 3 | **Logout** | `POST /api/v1/auth/logout` | Send `Authorization: Bearer <accessToken>` and body `{"refreshToken":"..."}`. Backend blacklists access `jti` in `revoked_tokens` and revokes all active refresh tokens. Always clear `SecureTokenStorage`, `SessionManager`, and Room DB (`database.clearAllTables()`) even if the network call fails. |
| 4 | **Forgot Password** | `POST /api/v1/auth/forgot-password` | Send `{"identifier":"...","role":"STUDENT|PARENT"}`. Always returns `200` (enumeration-safe) with `maskedDestination`, `verificationToken`, and `expiresInSeconds` (`600`). Carry `verificationToken` + `identifier` to OTP screen. |
| 5 | **Verify OTP** | `POST /api/v1/auth/verify-otp` | Send `{"identifier":"...","otp":"6-digits","verificationToken":"..."}`. Max 5 attempts; single-use. Persist returned `resetToken`. |
| 6 | **Reset Password** | `POST /api/v1/auth/reset-password` | Send `{"resetToken":"...","newPassword":"..."}` (8–72 chars, >=1 letter, >=1 digit). Revokes all refresh tokens; navigate user back to Login. |
| 7 | **Change Password** | `POST /api/v1/auth/change-password` | Authenticated `Bearer`. Send `{"currentPassword":"...","newPassword":"..."}`. Rejects wrong current password (`400 INVALID_CREDENTIALS`) and identical new password (`400 VALIDATION_ERROR`). Revokes all refresh tokens on success. |
| 8 | **Session Validation (`/me`)** | `GET /api/v1/auth/me` | Called on cold launch (`SplashFragment` / `MainActivity`) when a stored token exists. Refreshes college timezone/date/time formats, min attendance %, active status, linked `wards`, and profile DTOs. |
| 9 | **Role Mismatch / Unauthorized Rejection** | `Login` (`expectedRole`) & Role Routes | Passing `expectedRole: "STUDENT"` with a `PARENT` or `FACULTY` account returns `403 ROLE_FORBIDDEN`. Accessing `/api/v1/parent/**` as `STUDENT` (or vice versa) returns `403 ROLE_FORBIDDEN`. |
| 10 | **FCM Token Registration** | `POST /api/v1/notifications/fcm-token` | Call right after successful login (if `sessionManager.getFcmToken()` is present) and inside `TeachUsFirebaseMessagingService.onNewToken(...)` when logged in. Payload: `{"token":"...","platform":"ANDROID"}`. |

---

## 5. Verification Checklist Before App Testing

1. Backend running on port `8080` (`GET http://localhost:8080/actuator/health` -> `{"status":"UP"}`).
2. `JWT_SECRET` set to a 256-bit+ Base64 secret in backend environment (never committed).
3. Emulator pointed to `http://10.0.2.2:8080/api/v1/` (default in `TeachUsStudent`).
4. Ensure `TeachUsStudent` calls only verified Phase 2 endpoints (`/auth/**`, `/student/**`, `/parent/**`, `/notifications/fcm-token`) for live integration testing; Phase 3 academic endpoints (`/attendance/**`, `/timetable`, `/materials`, `/notices`, `/exams`, `/notifications`) are documented in `STUDENT_APK_API_MAPPING.md` and `PARENT_APK_API_MAPPING.md` as pending Phase 3.
