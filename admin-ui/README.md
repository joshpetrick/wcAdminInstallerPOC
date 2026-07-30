# Windchill Foundation Manager

A Java 21, Spring Boot, server-rendered administration application. It indexes shared foundation artifacts and edits generator-compatible profiles; it never runs Vagrant, VirtualBox, or arbitrary scripts.

## Local development

The Admin UI is its own Spring Boot application. IntelliJ does not need to
configure the repository root as a Maven project, and neither Maven nor
environment variables need to be installed/configured manually. From Windows,
double-click `run-admin-ui.cmd` or run:

```powershell
cd .\admin-ui
.\run-admin-ui.cmd
```

The launcher discovers Java 21 or later from `JAVA_HOME`, `PATH`, IntelliJ's
`%USERPROFILE%\.jdks` directory, and common Java installation directories. If
Java is not installed, install a Java 21 JDK through IntelliJ's **File > Project
Structure > SDKs** screen or from Eclipse Adoptium; setting `JAVA_HOME` is
optional. Java is the application runtime and therefore cannot be omitted.

For Maven-aware IDE features, opening `admin-ui/pom.xml` as a Maven project is
optional. The command-line launcher downloads the pinned Maven distribution on
first use. Its equivalent explicit command is:

```powershell
.\mvnw.cmd spring-boot:run
```

The Maven goal contains a colon: use `spring-boot:run`, not `spring-boot.cmd`.
On Linux or macOS, use `./mvnw spring-boot:run`.

If the first run cannot download Maven Wrapper, verify access to Maven Central
and configure the service or shell proxy. Delete a partial
`.mvn\wrapper\maven-wrapper.jar` before retrying.

The default `dev` profile uses file-backed H2. The initial development account is `wcadmin` / `wcadmin`; change it immediately. Override it with `WCADMIN_BOOTSTRAP_USERNAME` and `WCADMIN_BOOTSTRAP_PASSWORD`. Bootstrap is idempotent and never resets an existing account.

## Run all tests

You do not need to run test classes individually. From `admin-ui` on Windows,
run:

```powershell
.\run-all-tests.cmd
```

The launcher runs Maven's `test` lifecycle, which compiles the application and
automatically discovers every `*Test` class under `src/test/java`. The equivalent
cross-platform command is `./mvnw test`. Results are written to
`target/surefire-reports`.

In IntelliJ, right-click the `admin-ui/src/test/java` directory and select
**Run 'All Tests'** to create an IDE run configuration for the complete suite.

Once built with `mvnw.cmd clean package`, the executable JAR can be copied and
run independently of the source repository with `java -jar
target\foundation-manager-0.1.0.jar`. Production still requires a Java 21
runtime, as documented below.

## Source formatting

Java sources use four-space indentation and the checked-in `.clang-format`
rules. From the repository root, format production and test Java sources with:

```bash
find admin-ui/src/main/java admin-ui/src/test/java -name '*.java' -print0 \
  | xargs -0 clang-format -i
```

HTML, CSS, YAML, XML, and Markdown use two-space indentation as defined by the
root `.editorconfig`. IntelliJ users should enable EditorConfig support and use
**Code > Reformat Code** before committing.

## Production

Use Java 21 and activate `prod`. Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, both repository-root variables, a non-default bootstrap password, environment name, and session timeout. Terminate TLS at a trusted reverse proxy, set `WCADMIN_SECURE_COOKIE=true`, run under a dedicated identity, and back up PostgreSQL before migrations.

Windows services do not inherit interactive mapped drives. Prefer UNC paths and run the service as a domain identity with read access to foundations and write access only to profiles. Test access under the actual service identity. Do not place network credentials in application settings.
