# 10 — Windchill Foundation Manager Admin UI

## Architecture and security

`admin-ui` is an independently deployable Java 21 executable JAR. Spring MVC/Thymeleaf provides server-rendered pages; Spring Security provides BCrypt authentication, sessions, CSRF, request and method authorization, and security headers. JPA/Flyway use H2 locally and PostgreSQL in production. Shared files—not database blobs—remain authoritative. Opaque artifact IDs and normalized, real-path-confined resolution protect downloads. Audits intentionally omit passwords, hashes, tokens, credentials, and profile bodies.

Flyway owns `app_user`, `role`, `user_role`, settings, scans, indexed foundations/artifacts, profile records/revisions, audits, and login attempts. Back up PostgreSQL before upgrading and validate migrations in a staging copy.

## Operations

Follow `admin-ui/README.md` for startup and environment variables. Deploy behind TLS on an internal Windows or Linux server. Use a dedicated service identity, external secrets, log rotation, database backups, repository availability monitoring, read-only foundation permission, and controlled profile write permission. On Windows, configure the Java 21 executable, JAR/working directory, environment, log path, automatic restart, and domain service account in the service manager. Mapped drives frequently do not exist in service sessions; prefer UNC and test while running as the service account.

For Windows development, `admin-ui/run-admin-ui.cmd` starts the standalone
Spring Boot module. It discovers Java from IntelliJ-managed and standard JDK
locations, so importing the whole repository as Maven or defining `JAVA_HOME`
is not required. Java 21 remains a runtime prerequisite; the launcher explains
how to install it if no suitable runtime exists.

Scanner metadata order is manifest, validation report, saved profile, then labeled filename fallback. Malformed artifact metadata is isolated. A total repository failure retains the prior database inventory. Profile saves validate current generator constraints, preserve unknown object fields during modeled updates, use a temporary file and atomic move when supported, and reject stale edits.

## Troubleshooting

* **Repository not configured / UNC unreachable / access denied:** configure the root, verify DNS/network/share permissions, and test as the service identity.
* **Works interactively but fails as a service / mapped drive missing:** use UNC and grant the domain service account access.
* **Manifest missing / invalid JSON / box without metadata:** the inventory reports missing or invalid metadata; repair or republish the artifact group.
* **Duplicate profile ID or filename:** choose a unique safe ID. **Generator validation failure:** compare with the shared schema and `Generate-Package.ps1` rules.
* **PostgreSQL unavailable / migration failure:** restore connectivity, inspect server logs, and restore/test the backup; never edit Flyway history casually.
* **Admin already exists:** bootstrap is idempotent. **Admin locked out / final admin protection:** another active administrator must recover the account; the last active administrator cannot be disabled or demoted.
* **Locked profile file / concurrent modification:** release the external lock, refresh, review differences, and retry. Stale writes are rejected.
* **Scan already running / timeout / artifact modified during scan:** wait and retry; inspect sanitized server logs. A failed total scan retains prior inventory.
* **Unsafe download rejected:** use only a listed approved metadata artifact; raw paths and box downloads are not accepted.
* **Default password active:** change it from Account immediately or override bootstrap credentials before first production start.
* **CSRF failure / access denied:** reload the form and verify the account has `ROLE_ADMIN`; do not disable CSRF.
* **Incorrect Java / port in use:** install Java 21 and move the HTTP port with external Spring configuration.
