# CampusConnect Web

This is the standalone web edition in `CampusConnect-Web`. The original Java console application and its files in the parent directory are left unchanged.

CampusConnect is a responsive Spring Boot application for submitting and tracking anonymous campus complaints. It includes a public landing page, optional student accounts, private complaint tracking, and an administrator dashboard.

## Privacy by design

- The complaint form never requests a name, email, phone number, or student ID.
- A complaint has no relationship to a user/account entity. Student accounts are optional and are used only to sign in to the student workspace.
- The private tracking code is generated from cryptographically secure random bytes. Only its SHA-256 hash is stored; the plaintext code is returned once in the submission response.
- Administrators can see complaint IDs, categories, descriptions, locations, dates, and status, but never tracking codes or student-account identities.
- Status history records status and timestamp, with an optional administrative update note. Notes are visible to someone who has the private tracking code, so staff should not include sensitive information.

Anonymity has practical limits. Network addresses, request timing, browser data, hosting-provider telemetry, backups, and application/server logs may identify or correlate users. Database administrators and authorized infrastructure operators can access complaint contents. Do not include names or identifying details in a report. A production deployment should review reverse-proxy and hosting logs, restrict operational access, encrypt backups, apply a retention policy, use HTTPS, and document who can access report contents.

## Requirements

- JDK 17+
- Maven 3.6+
- No database installation is needed for the default local demo profile (it uses an H2 file database at `./campusconnect-db`).
- MySQL 8+ is supported with the `mysql` Spring profile.

## Run locally in VS Code

1. Open `CampusConnect-Web` in VS Code and install the **Extension Pack for Java** (including Spring Boot support, if available).
2. In the integrated PowerShell terminal, confirm Java and Maven are available:

   ```powershell
   java -version
   mvn -version
   ```

3. Optional: create an initial administrator account. Use a unique password of at least 12 characters. For the current PowerShell session:

   ```powershell
   $env:CAMPUSCONNECT_ADMIN_USERNAME = "campus-admin"
   $env:CAMPUSCONNECT_ADMIN_PASSWORD = "Choose-A-Unique-Password-12"
   ```

   The initial administrator is created only when the username does not already exist. Do not use the example password in a real environment.

4. Start the website:

   ```powershell
   mvn spring-boot:run
   ```

5. Open [http://localhost:8080](http://localhost:8080). The default demo profile stores its H2 database locally and keeps data between restarts.

For a packaged local run:

```powershell
mvn clean package
java -jar target\campusconnect-1.0.0.jar
```

To load the site in VS Code's built-in browser, use the same local URL after the application has started. If the parent folder is open, run Maven with `mvn -f CampusConnect-Web\pom.xml spring-boot:run`.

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
mvn spring-boot:run
```

The MySQL profile creates/updates tables using Hibernate. For production, manage schema changes with reviewed database migrations and use TLS and restricted database permissions.

## Try the application

1. Submit a report on the home page. Category, location, and a description of at least 10 characters are required. No account is needed.
2. Copy the complaint ID and private tracking code shown after submission. The private code is never displayed again.
3. Enter both values in **Check on your concern** to view the current status and its history. The tracking code is sent in a POST body rather than a URL.
4. Register an optional student account from **Student access**, or sign in with the administrator account configured above.
5. The administrator workspace shows status totals and reports. Change a report's status in its row; updates are recorded in the status history.

Categories are `INFRASTRUCTURE`, `CLEANLINESS`, `HARASSMENT`, `ACADEMIC`, and `OTHER`. Statuses are `PENDING`, `IN_PROGRESS`, `RESOLVED`, and `REJECTED`.

## REST API

- `POST /api/complaints` — submit anonymously; returns complaint ID and one-time private tracking code.
- `POST /api/complaints/track` — privately view complaint and status history using a JSON body (`complaintId` and `trackingCode`).
- `POST /api/auth/register` — create an optional student account with username and password.
- `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout` — session authentication.
- `GET /api/admin/stats` — administrator-only status totals.
- `GET /api/admin/complaints?category=&status=&search=&page=&size=` — administrator-only paginated report list.
- `PUT /api/admin/complaints/{complaintId}/status` — administrator-only status update, with an optional public-facing status note (`{"status":"IN_PROGRESS","note":"Facilities team has been assigned."}`).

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
- This project copy compiles from its own standard `src/main/java/` tree. Existing console prototype source in the parent folder is not used or modified.

## Validation

Run the project checks with:

```powershell
mvn test
```
