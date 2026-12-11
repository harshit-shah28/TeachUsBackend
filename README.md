# Teach Us Backend (Spring Boot + MySQL + JWT)

Backend REST API service for the **Teach Us** platform supporting the **Teach Us Student & Parent Android APK** and future Faculty/Admin portals.

## Technology Stack
- Java 21, Spring Boot 4.0.10 (Maven)
- Spring Web MVC, Spring Security (Stateless JWT via `jjwt`), Spring Data JPA, Bean Validation
- MySQL / MariaDB (`teach_us_db`) + Flyway migrations (`db/migration/V1__initial_schema.sql`)
- OpenAPI / Swagger UI (`springdoc-openapi-starter-webmvc-ui`)
- Spring Boot Actuator (`/actuator/health`)

## Database Setup
1. Start MySQL / MariaDB on `localhost:3306`.
2. Create the database:
   ```sql
   CREATE DATABASE IF NOT EXISTS teach_us_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
3. Flyway automatically applies `src/main/resources/db/migration/V1__initial_schema.sql` on startup.

## Environment Variables
Copy `.env.example` or export environment variables (never commit `.env` or real secrets):
- `DB_URL` (default: `jdbc:mysql://localhost:3306/teach_us_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: empty for local XAMPP)
- `JWT_SECRET` (**required**, Base64 or raw secret >= 256 bits)
- `DEV_SEED_PASSWORD` (optional in `dev` profile to seed `student1`, `student2`, `parent1`, `parent2`, `faculty1`, `admin1`)

## Running Locally
```powershell
$env:SPRING_PROFILES_ACTIVE="dev"
$env:JWT_SECRET="<256-bit-base64-secret>"
$env:DEV_SEED_PASSWORD="<your-local-dev-password>"
.\mvnw.cmd spring-boot:run
```

## API Documentation & Health
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health Check: `http://localhost:8080/actuator/health`

## Android Client Integration
- **Android Emulator**: Configured via `BuildConfig.API_BASE_URL = "http://10.0.2.2:8080/api/v1/"` in `TeachUsStudent/app/build.gradle.kts` (`network_security_config.xml` permits cleartext HTTP to `10.0.2.2` / `localhost` for local dev).
- **Physical Android Device on Same LAN**:
  1. Find your machine's LAN IP (`ipconfig`), e.g. `192.168.1.50`.
  2. Ensure Windows Firewall allows TCP port `8080` on private networks.
  3. Update `API_BASE_URL` in `TeachUsStudent/app/build.gradle.kts` (e.g. a local buildConfig override) to `http://<LAN_IP>:8080/api/v1/` and add `<domain includeSubdomains="false"><LAN_IP></domain>` to `network_security_config.xml` for debug builds only, or use `adb reverse tcp:8080 tcp:8080` with `http://127.0.0.1:8080/api/v1/`.
  4. In production, enforce HTTPS (`https://`) with TLS certificates.

## Testing
```powershell
.\mvnw.cmd clean test
```