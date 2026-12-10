# CampusConnect

CampusConnect is a responsive Spring Boot application for submitting and tracking anonymous campus complaints. It includes a public landing page, optional student accounts, private complaint tracking, and an administrator dashboard.

## Privacy by design

- The complaint form never requests a name, email, phone number, or student ID.
- A complaint has no relationship to a user/account entity. Student accounts are optional and are used only to sign in to the student workspace.
- The private tracking code is generated from cryptographically secure random bytes. Only its SHA-256 hash is stored; the plaintext code is returned once in the submission response.
- Administrators can see complaint IDs, categories, descriptions, locations, dates, and status, but never tracking codes or student-account identities.
- Status history records each status change and an optional public-facing progress or solution note. Notes are visible only through the complaint's private tracking credentials.

Anonymity has practical limits. Network addresses, request timing, browser data, hosting-provider telemetry, backups, and application/server logs may identify or correlate users. Database administrators and authorized infrastructure operators can access complaint contents. Do not include names or identifying details in a report. A production deployment should review reverse-proxy and hosting logs, restrict operational access, encrypt backups, apply a retention policy, use HTTPS, and document who can access report contents.

## Requirements

- JDK 17+
- No system Maven installation is required; the included Maven Wrapper downloads Maven on first use.
- Internet access is required the first time Maven dependencies and the wrapper distribution are resolved.
- No database installation is needed for the default local demo profile (it uses an H2 file database at `./campusconnect-db`).
- MySQL 8+ is supported with the `mysql` Spring profile.

## Run locally in VS Code

1. Open the `CampusConnect` **project root**—the folder containing `pom.xml`—in VS Code. Do not open `src` or `src/main/java` as the workspace folder. Install the **Extension Pack for Java** (including Spring Boot support, if available).
2. In the integrated PowerShell terminal, confirm Java is available:

   ```powershell
   java -version
   .\mvnw.cmd -version
   ```

3. Optional: create an initial administrator account. Use a unique password of at least 12 characters. For the current PowerShell session:

   ```powershell
   $env:CAMPUSCONNECT_ADMIN_USERNAME = "campus-admin"
   $env:CAMPUSCONNECT_ADMIN_PASSWORD = "Choose-A-Unique-Password-12"
   ```

   The initial administrator is created only when the username does not already exist. Do not use the example password in a real environment.

Student registration passwords are required but have no minimum length and may be up to 72 characters. Use a strong, unique password. Username validation remains unchanged.

4. Start the website from the project root:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

5. Open [http://localhost:8080](http://localhost:8080). The default demo profile stores its H2 database locally and keeps data between restarts.

For a packaged local run:

```powershell
.\mvnw.cmd clean package
java -jar target\campusconnect-1.0.0.jar
```

To load the site in VS Code's built-in browser, use the same local URL after the application has started.

If Java diagnostics are stale after opening the project root, run **Maven: Reload All Maven Projects** and then **Java: Clean Java Language Server Workspace** from the Command Palette. Maven’s `src/main/java` source root is configured by the POM; Java package declarations should remain `com.campusconnect...`.

## Use MySQL

Create a dedicated database and account using a MySQL administrative account:

```sql
CREATE DATABASE campusconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'campusconnect'@'localhost' IDENTIFIED BY 'use-a-unique-database-password';
GRANT ALL PRIVILEGES ON campusconnect.* TO 'campusconnect'@'localhost';
```

Set environment variables in the same PowerShell terminal used to start the application:

```powershell
$env:SPRING_PROFILES_ACTIVE = "mysql"
$env:DB_URL = "jdbc:mysql://localhost:3306/campusconnect?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "campusconnect"
$env:DB_PASSWORD = "your-database-password"
$env:CAMPUSCONNECT_ADMIN_USERNAME = "campus-admin"
$env:CAMPUSCONNECT_ADMIN_PASSWORD = "your-unique-admin-password-at-least-12-characters"
.\mvnw.cmd spring-boot:run
```

The MySQL profile creates/updates tables using Hibernate. For production, manage schema changes with reviewed database migrations and use TLS and restricted database permissions.

## Deploy on Railway

The root project includes a Dockerfile for Railway's Java 17 runtime. Keep the GitHub repository private and do not commit local H2 database files or production credentials.

1. Create a Railway project from the GitHub repository and add a MySQL service.
2. In the application service variables, set `SPRING_PROFILES_ACTIVE=mysql`.
3. Set `DB_URL` to `jdbc:mysql://<MYSQLHOST>:<MYSQLPORT>/<MYSQLDATABASE>?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`, using the private connection values from the Railway MySQL service. Set `DB_USERNAME` to its `MYSQLUSER` and `DB_PASSWORD` to its `MYSQLPASSWORD`.
4. Set `CAMPUSCONNECT_ADMIN_USERNAME` and a unique `CAMPUSCONNECT_ADMIN_PASSWORD` of at least 12 characters as Railway secrets. Do not use the local demo credentials.
5. Generate a public domain for the application service. The container listens on Railway's `PORT`; `/` can be used as its health-check path.

The production profile requires all database connection variables and does not create the local demo administrator.

## Try the application

### Demo login credentials

- **Student:** `student-test` / `x` (create this account from the Student sign-in dialog, or register any account)
- **Administrator:** `campus-admin` / `CampusAdmin123!`

1. Submit a report on the home page. Category, location, and a description of at least 10 characters are required. No account is needed.
2. Save the complaint ID and one-time private tracking code shown after submission.
3. Select **Continue to tracking** to open the tracker with both values filled in, or enter them manually under **Check on your concern**. The tracking code is sent in a POST body rather than a URL.
4. Review the current status and status history. Staff notes appear with the updates; if none have been posted yet, check back later with the same codes.
5. Register an optional student account from **Student access**, or sign in with the administrator account configured above. The student workspace links to anonymous reporting and private complaint tracking.
6. The administrator workspace shows status totals and reports. Change a report's status and optionally add a public-facing progress or solution note; the reporter can view it with their private tracking credentials.

Categories are `INFRASTRUCTURE`, `CLEANLINESS`, `HARASSMENT`, `ACADEMIC`, and `OTHER`. Current selectable statuses are `PENDING`, `IN_PROGRESS`, `SOLVED`, and `REJECTED`. Existing `RESOLVED` records remain readable for compatibility but are not offered as a new status.

## REST API

- `POST /api/complaints` — submit anonymously; returns complaint ID and one-time private tracking code.
- `POST /api/complaints/track` — privately view complaint and status history using a JSON body (`complaintId` and `trackingCode`).
- `POST /api/auth/register` — create an optional student account with username and password.
- `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout` — session authentication.
- `GET /api/admin/stats` — administrator-only status totals.
- `GET /api/admin/complaints?category=&status=&search=&page=&size=` — administrator-only paginated report list.
- `PUT /api/admin/complaints/{complaintId}/status` — administrator-only status update, optionally with a reporter-visible note (`{"status":"SOLVED","note":"The dispenser has been repaired."}`).

The web frontend uses the same-origin session cookie and CSRF token for state-changing requests.

Example complaint request body for API testing:

```json
{
  "category": "CLEANLINESS",
  "description": "The water dispenser near the library entrance has been out of service.",
  "location": "Library, north entrance"
}
```

## Project layout

- `src/main/java/com/campusconnect/controller` — REST endpoints and API error handling.
- `src/main/java/com/campusconnect/service` — authentication and complaint business rules.
- `src/main/java/com/campusconnect/model` — database entities, with no identity-to-complaint mapping.
- `src/main/java/com/campusconnect/repository` — Spring Data JPA repositories.
- `src/main/resources/static` — responsive web app (HTML, CSS, JavaScript).
- `src/main/resources/application-*.properties` — demo H2 and configurable MySQL profiles.
- `CampusConnect-Console/` — preserved original standalone console prototype, built as an independent Java 17 Maven project.
- `CampusConnect-Web/` — a separate Spring Boot project copy with its own `pom.xml`; it is not compiled as part of this root project.
- The Spring Boot application compiles from the standard `src/main/java/` tree; the console source files are not on its classpath.

## Validation

Run the project checks with:

```powershell
.\mvnw.cmd test
```
