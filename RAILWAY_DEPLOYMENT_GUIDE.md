# TeachUsBackend — Beginner-Friendly Railway Deployment Guide

This guide explains how to deploy `TeachUsBackend` (for the unified **Teach Us Student + Parent Android APK**) to **Railway** with managed **MySQL**, **Flyway** automatic migrations, and persistent document storage.

---

## Prerequisites

1. A [Railway](https://railway.app) account.
2. Your private `TeachUsBackend` repository pushed to GitHub (see `GITHUB_UPLOAD_GUIDE.md`).
3. A strong 256-bit+ Base64 JWT secret generated locally (never commit this value):
   ```powershell
   # PowerShell example to generate a random 48-byte Base64 secret:
   $bytes = New-Object byte[] 48; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes); [Convert]::ToBase64String($bytes)
   ```

---

## Step 1: Create a Railway Project & MySQL Database

1. Open your Railway Dashboard -> click **New Project**.
2. Choose **Deploy MySQL** (or click **+ Create** -> **Database** -> **Add MySQL**).
3. Wait until the MySQL service status shows **Active / Online**.
4. Railway automatically creates internal reference variables on this MySQL service:
   - `MYSQLHOST`
   - `MYSQLPORT`
   - `MYSQLDATABASE`
   - `MYSQLUSER`
   - `MYSQLPASSWORD`

---

## Step 2: Add the Spring Boot Backend Service

1. Inside the same Railway project, click **+ Create** -> **GitHub Repo**.
2. Authorize Railway to access your private GitHub account if prompted, then select **`TeachUsBackend`**.
3. Railway automatically detects the root **`Dockerfile`** (`maven:3.9.9-eclipse-temurin-21-alpine` -> `eclipse-temurin:21-jre-alpine`).

---

## Step 3: Attach Persistent Volume for Study Materials & Notices

1. Click your `TeachUsBackend` service in Railway -> **Volumes** tab -> **Add Volume**.
2. Set the **Mount Path** to:
   ```text
   /data/teachus/storage
   ```
   *(Matches `TEACHUS_STORAGE_DIR=/data/teachus/storage` in `application-prod.yml` and `Dockerfile`.)*

---

## Step 4: Configure Production Environment Variables

Go to your `TeachUsBackend` service -> **Variables** tab and add the variables documented in `RAILWAY_ENVIRONMENT_VARIABLES.md`:

- `SPRING_PROFILES_ACTIVE=prod`
- `DB_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?sslMode=PREFERRED&allowPublicKeyRetrieval=true&serverTimezone=UTC`
- `DB_USERNAME=${{MySQL.MYSQLUSER}}`
- `DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}`
- `DB_DRIVER=com.mysql.cj.jdbc.Driver`
- `JWT_SECRET=<paste-your-generated-base64-secret>`
- `JWT_ISSUER=teachus-backend`
- `TEACHUS_STORAGE_DIR=/data/teachus/storage`

*(Optional one-time initial seed for an empty online database — see Step 6 below.)*

---

## Step 5: Configure Health Check & Generate Public HTTPS Domain

1. In your `TeachUsBackend` service -> **Settings**:
   - **Healthcheck Path**: `/actuator/health`
2. Under **Networking** -> **Public Networking**, click **Generate Domain**.
3. Railway assigns a public HTTPS URL (for example `https://<service-name>.up.railway.app`).
4. If you later serve any web client, set `CORS_ALLOWED_ORIGINS` to that exact `https://` URL. (Native Android Retrofit/OkHttp clients do not require browser CORS origins.)

---

## Step 6: Optional One-Time Initial Demo Seed (Fresh Database Only)

If your new Railway MySQL database is empty and you want initial demo college, student, parent, ward-mapping, timetable, attendance, exam, result, notice, and study-material records:

1. **Before or during first deploy**, temporarily add:
   - `BOOTSTRAP_SEED_ENABLED=true`
   - `BOOTSTRAP_SEED_PASSWORD=<strong-12+-char-password-you-choose>`
   *(Production enforces a minimum of 12 characters; shorter passwords are ignored.)*
2. Deploy the service and check **Deploy Logs**:
   - Flyway automatically creates all 17 tables (`V1__initial_schema.sql`, `V2__academic_modules.sql`).
   - `DevDataInitializer` + `AcademicDevDataInitializer` insert initial sample records once (`if (userRepository.count() > 0)` prevents duplicates on restarts).
3. **Immediately disable seeding after initial boot**:
   - Change `BOOTSTRAP_SEED_ENABLED=false`
   - Remove `BOOTSTRAP_SEED_PASSWORD` from Railway Variables.
   - Let Railway redeploy with seeding disabled.

---

## Step 7: Verify Live Deployment

1. Open `https://<your-railway-domain>/actuator/health` in a browser or curl:
   - Expected response: `{"status":"UP"}` (HTTP `200`).
2. Confirm Swagger UI is **disabled** in production:
   - `https://<your-railway-domain>/swagger-ui.html` should return `404`.
3. Provide the generated `https://<your-railway-domain>` URL when building the **TeachUsStudent** APK (`-PTEACHUS_API_BASE_URL=https://<your-railway-domain>/api/v1/`).

---

## Known Deferred Limitation

- **Forgot Password Email OTP**: SMTP email delivery is deferred. `LoggingOtpDispatcher` logs only a masked email destination and does not send emails to user inboxes.
