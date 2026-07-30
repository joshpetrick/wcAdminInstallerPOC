# Windchill Foundation Manager

A Java 21, Spring Boot, server-rendered administration application. It indexes shared foundation artifacts and edits generator-compatible profiles; it never runs Vagrant, VirtualBox, or arbitrary scripts.

## Local development

Install Java 21 and set `JAVA_HOME` (or put `java.exe` on `PATH`). A separate
Maven installation is **not** required: the Maven Wrapper downloads the pinned
Maven distribution on first use.

```powershell
cd .\admin-ui
.\mvnw.cmd spring-boot:run
```

The Maven goal contains a colon: use `spring-boot:run`, not
`spring-boot.cmd`. On Linux or macOS, use `./mvnw spring-boot:run`.

If the first run cannot download Maven Wrapper, verify access to Maven Central
and configure the service or shell proxy. Delete a partial
`.mvn\wrapper\maven-wrapper.jar` before retrying.

The default `dev` profile uses file-backed H2. The initial development account is `wcadmin` / `wcadmin`; change it immediately. Override it with `WCADMIN_BOOTSTRAP_USERNAME` and `WCADMIN_BOOTSTRAP_PASSWORD`. Bootstrap is idempotent and never resets an existing account.

## Production

Use Java 21 and activate `prod`. Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, both repository-root variables, a non-default bootstrap password, environment name, and session timeout. Terminate TLS at a trusted reverse proxy, set `WCADMIN_SECURE_COOKIE=true`, run under a dedicated identity, and back up PostgreSQL before migrations.

Windows services do not inherit interactive mapped drives. Prefer UNC paths and run the service as a domain identity with read access to foundations and write access only to profiles. Test access under the actual service identity. Do not place network credentials in application settings.
