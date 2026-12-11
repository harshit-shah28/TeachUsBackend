# TeachUsBackend — Railway Environment Variables Reference

Configure these variables in **Railway -> `TeachUsBackend` Service -> Variables**.
Never commit real values into Git or `.env`.

---

## 1. Required Production Variables

| Variable | Example / Railway Reference Value | Notes |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` | Activates `application-prod.yml` (disables Swagger, sets `ddl-auto=validate`, hides error details). |
| `DB_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?sslMode=PREFERRED&allowPublicKeyRetrieval=true&serverTimezone=UTC` | References the Railway MySQL plugin directly. Use `sslMode=REQUIRED` if connecting over a TLS-enforced proxy. |
| `DB_USERNAME` | `${{MySQL.MYSQLUSER}}` | Provided by Railway MySQL service. |
| `DB_PASSWORD` | `${{MySQL.MYSQLPASSWORD}}` | Provided by Railway MySQL service. |
| `DB_DRIVER` | `com.mysql.cj.jdbc.Driver` | MySQL 8.x Connector/J driver (default in `application-prod.yml`). |
| `JWT_SECRET` | `<Base64 256-bit+ random string>` | **Mandatory.** Startup fails if blank or shorter than 32 bytes (256 bits). |
| `TEACHUS_STORAGE_DIR` | `/data/teachus/storage` | Must match the Railway persistent volume mount path. |

---

## 2. Port & Networking Variables

| Variable | Value | Notes |
| --- | --- | --- |
| `PORT` | *(Injected automatically by Railway)* | `application-prod.yml` binds `server.port=${PORT:${SERVER_PORT:8080}}`. Do not hardcode unless overriding locally. |
| `CORS_ALLOWED_ORIGINS` | *(Leave unset, or `https://<your-frontend-domain>`)* | Empty by default in `prod` (browser CORS blocked unless explicitly allowed; Android Retrofit clients do not require CORS). |

---

## 3. JWT & Security Tuning (Optional — Have Safe Defaults)

| Variable | Default in `prod` | Notes |
| --- | --- | --- |
| `JWT_ISSUER` | `teachus-backend` | Included in JWT `iss` claim and validated on every request. |
| `JWT_ACCESS_EXPIRATION_SECONDS` | `900` | 15 minutes access token lifetime. |
| `JWT_REFRESH_EXPIRATION_SECONDS` | `604800` | 7 days refresh token lifetime (rotated on refresh). |
| `AUTH_MAX_FAILED_ATTEMPTS` | `5` | Brute-force lockout threshold per identifier + IP. |
| `AUTH_LOCK_MINUTES` | `15` | Lockout duration in minutes after exceeding max failed attempts. |
| `DB_POOL_MAX_SIZE` | `10` | HikariCP max connections. |
| `DB_POOL_MIN_IDLE` | `2` | HikariCP minimum idle connections. |

---

## 4. One-Time Initial Demo Seed (Optional — Disable After First Boot)

| Variable | First Boot Value | After First Boot | Notes |
| --- | --- | --- | --- |
| `BOOTSTRAP_SEED_ENABLED` | `true` *(only if seeding an empty DB)* | `false` | Default is `false`. Idempotent: skips if `users` / `subjects` already exist. |
| `BOOTSTRAP_SEED_PASSWORD` | `<strong 12+ char password>` | *(Delete variable)* | Required when `BOOTSTRAP_SEED_ENABLED=true` in `prod`; ignored if < 12 chars. |

---

## 5. Optional Push Notifications (FCM)

| Variable | Default | Notes |
| --- | --- | --- |
| `FCM_ENABLED` | `false` | Leave `false` unless configuring Firebase legacy/HTTP push endpoint. |
| `FCM_ENDPOINT` | *(empty)* | Push gateway URL if enabled. |
| `FCM_SERVER_KEY` | *(empty)* | Secret server key if enabled. |
