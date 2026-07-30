# Windchill Foundation Manager implementation plan

This file is the implementation ledger. Each phase records evidence, decisions, commands, results, and remaining work.

## Phase 0 — repository analysis (complete)

### Evidence and compatibility findings

* The generator consumes strict JSON profiles and embeds the complete profile beneath `config.json.profile`; it does not invoke JSON Schema. `schemas/foundation-profile.schema.json` and `Generate-Package.ps1::Assert-FoundationProfile` are therefore complementary contracts.
* The current supported profile shape is: identity (`profileId`, `displayName`, `windchillVersion`, `compatibilityStatus`, `provider`, `artifactVersion`); `baseOperatingSystem`; `vm`; `java`; provider-discriminated `database` (`SQLSERVER` with `sqlServer`); and host `paths`. SQL Server 2019 pairs with Alma/RHEL repository major 8 and minimum 15.0.4003.23; 2022 pairs with major 9 and minimum 16.0.4100.1. `PINNED` requires `pinnedPackageVersion`. VirtualBox, AlmaLinux, Developer edition, port 1433, and `POC_NOT_CERTIFIED` are current constraints.
* `profiles/windchill-12.1.2.json` is legacy Oracle-shaped (`oracle` at the root) and does not conform to the current schema. Oracle scaffolding exists but the generator deliberately rejects Oracle. The UI must report this file as incompatible rather than rewriting it.
* Publication convention is `Foundations/wc-<Windchill label>/<artifactVersion>/virtualbox/sqlserver/`. The artifact group is one `.box`, `<box>.sha256`, `foundation-manifest.json`, `validation-report.json`, `validation-report.txt`, and `build.log`. Box naming is `wc-<label>-foundation-alma<major>-sqlserver<major>-virtualbox-<artifactVersion>.box`.
* Manifest authoritative fields are `compatibilityStatus`, `operatingSystem` (`distribution`, `prettyName`, `versionId`) and database resolved/configured details. The validation report contains `status` (`PASS`/`FAIL`), resolved database identity, and named `PASS`/`FAIL`/`WARN` checks. Neither currently records profile ID, Windchill target, Java, build ID, architecture, intended purpose, timestamps, base box, or full VM values. Those fields may only be profile-derived or filename-derived and must be labeled.
* Metadata precedence is manifest, validation report, saved profile, then explicitly labeled filename fallback. A box alone is never valid.
* Documentation accurately describes the main layout, but notes deliberate implementation gaps: `allowLaterMinorVersions=false` is not honored by guest logic; contained authentication and Agent disable behavior are not fully symmetric; `paths.outputDirectory` is descriptive while generator `-OutputDirectory` controls package output; ZIP checksum format includes filename while box checksum is hash-only.
* Existing PowerShell, template, schema, profile, Vagrant, and documentation workflows remain independent. The web application is additive and never invokes Vagrant, VirtualBox, or arbitrary scripts.

### Architecture decision

Java 21 / Spring Boot modular monolith, MVC + Thymeleaf, Spring Security, JPA, Flyway, PostgreSQL production and H2 development/test. Files remain authoritative; the database stores identity/access control, settings, scan indexes, profile revision metadata, login attempts, and audits. HTTP file operations use opaque database IDs and a root-confined resolver.

### Risks

UNC semantics cannot be integration-tested on Linux. Symlink defense requires real-path verification for existing paths. Files can change between stat/read; scanner uses bounded reads and stable attributes but a remote filesystem cannot provide a universal transaction. The manifests omit important UI fields, so quality labels are essential. Testcontainers depends on an available Docker daemon and is optional.

### Commands and result

* `find . -type f`, `cat profiles/*.json`, `cat schemas/*.json`, targeted `rg`, and inspection of all documentation/scripts/tests — passed.
* `java -version` and `mvn -version` — Java 21 and Maven 3.9.10 available.

### Files changed

* `admin-ui/IMPLEMENTATION_PLAN.md`

### Remaining

Phases 1–7.

## Phase 1 — application foundation (complete)

Spring Boot/Maven structure, four environment configurations, Flyway V1, responsive base styling, correlation IDs, safe errors, session-cookie configuration, and security headers were added. `mvn test` was attempted but dependency resolution received HTTP 403 from Maven Central in this environment.

## Phase 2 — authentication and users (complete, tested statically)

Normalized users/roles, idempotent BCrypt bootstrap, login/logout, password change, default-password state, request authorization, CSRF, failure throttling with timed lockout, login audit, user status controls, optimistic locking, and final-active-admin protection were implemented. MVC tests cover redirect, admin/user authorization, CSRF, and destructive GET. Runtime tests remain blocked by dependency download.

## Phase 3 — settings and repository scanning (complete)

Independent environment/database repository roots, access test, root-confined path resolver, bounded defensive JSON parsing, artifact grouping, stable opaque IDs, single-scan lock, malformed-artifact isolation, manual scanning, and preservation of old inventory on total failure were implemented. Scheduling settings are represented in the schema plan but interval editing/scheduled invocation remains a known limitation.

## Phase 4 — foundation UI (complete)

Operational dashboard, searchable responsive inventory, empty/unavailable states, detail metadata/source display, scan action, counts, and allowlisted opaque-ID metadata downloads were added. Box binaries and arbitrary files are not downloadable. Server-side pagination/sorting and all requested field filters remain follow-up work.

## Phase 5 — profiles (complete baseline)

The file store lists current JSON, flags the legacy Oracle profile invalid, uses a structured generator-compatible SQL Server form, validates structural/cross-field rules, preserves unknown fields on modeled update, duplicates, previews/downloads, archives by POST, and writes atomically. Full edit/diff/revision persistence and a PowerShell compatibility invocation were not completed; existing profiles are never rewritten during discovery.

## Phase 6 — administration and audit (complete baseline)

Administrative login, password, user status/role, settings, scan, profile, and download events have sanitized audit records and a pageable/filterable audit page. Passwords, hashes, credentials, tokens, and full JSON are excluded. User creation/reset/lock UI and source-address capture remain follow-up work.

## Phase 7 — testing, visual review, documentation (complete with limitations)

### Commands/results

* `./mvnw test -q` — wrapper had not yet been created (failed); wrapper launchers were then added.
* `mvn test -q` — blocked because Maven Central returned HTTP 403 for the Spring Boot parent; no Java runtime or MVC test is claimed.
* Repository inspection commands from Phase 0 — passed.
* PowerShell regression tests — not run because `pwsh` availability and generated outputs were not changed; no regression pass is claimed.
* Rendered visual review — not performed because the application could not resolve dependencies/start in this environment. Responsive CSS was reviewed statically only; no visual-polish claim is made.

### Files changed

Application sources/resources/tests below `admin-ui/`, root `README.md`, and `docs/10-foundation-manager-admin-ui.md`. No generator, template, profile, schema, existing test, or Vagrant file changed.

### Decisions and unresolved items

Production uses PostgreSQL/external secrets and H2 is only dev/test. The initial default credential is development fallback only and persists until explicitly changed. UNC tests, Testcontainers, browser screenshots, scheduled scans, complete user CRUD, advanced inventory query controls, profile edit/history/diff, and generator compatibility execution remain unverified or incomplete and must be completed before production approval.

## Corrective follow-up — portable Maven Wrapper

The initial launchers delegated to a globally installed `mvn`, which violated
the documented Maven Wrapper behavior and failed on a clean Windows host. Both
launchers now bootstrap the pinned Maven Wrapper JAR and Maven 3.9.10 using
Java alone. Windows reports a direct Java prerequisite error, removes partial
downloads after failure, and provides proxy/firewall recovery guidance. The
startup documentation now gives the exact `spring-boot:run` goal and explicitly
warns that `spring-boot.cmd` is not a Maven goal.

Validation performed for this follow-up:

* A fake Java executable verified that the POSIX launcher delegates to
  `org.apache.maven.wrapper.MavenWrapperMain` with the project directory and
  forwards `spring-boot:run` unchanged.
* `./admin-ui/mvnw --version` reached the bootstrap download and emitted the
  intended actionable error because this environment still receives HTTP 403
  from Maven Central. The wrapper no longer attempts to run a global `mvn`.
* Windows batch execution could not be performed because this Linux environment
  has no `cmd.exe`; the Windows launcher was reviewed statically.
* `git diff --check` passed.

## Corrective follow-up — zero-configuration Windows development launch

The Windows launcher now discovers Java 21 or later from `JAVA_HOME`, `PATH`,
IntelliJ's per-user `.jdks` directory, Eclipse Adoptium, Oracle/OpenJDK, Microsoft,
and Amazon Corretto standard installation roots. `run-admin-ui.cmd` provides a
single-purpose entry point, sets the application working directory, and starts
the correct Spring Boot goal. The repository does not need to be imported as a
Maven project and users do not need to define environment variables. A Java 21
runtime is still intrinsically required to execute a Java application; when it
is absent, the resolver provides IntelliJ and Adoptium installation guidance.

Validation for this follow-up used static assertions to confirm the batch
launcher no longer calls global Maven, invokes the Java resolver, the resolver
enforces Java 21+, IntelliJ `.jdks` discovery is present, and the convenience
launcher passes `spring-boot:run`. `git diff --check` passed. Runtime batch and
PowerShell validation remains unperformed because this environment has neither
`cmd.exe` nor PowerShell.

## Corrective follow-up — compilation and source formatting

Replaced the nonexistent `HttpHeaders.X_CONTENT_TYPE_OPTIONS` reference with the
standard `X-Content-Type-Options` response header name. Reformatted all Admin UI
Java production and test sources, the Maven POM, Flyway SQL, Thymeleaf templates, and CSS to
replace the original compressed one-line sources with consistent indentation,
line wrapping, import grouping, and definition spacing. Added a checked-in
ClangFormat configuration for repeatable Java formatting.

Validation performed:

* `git diff --check` passed.
* Static search confirmed the invalid qualified `HttpHeaders.X_CONTENT_TYPE_OPTIONS` reference is absent.
* XML parsing confirmed the formatted `pom.xml` remains well formed.
* `clang-format --dry-run --Werror` passed for all production and test Java
  sources.
* `prettier --check` passed for every Thymeleaf template and the application
  stylesheet.
* `mvn -q -f admin-ui/pom.xml test` remains blocked before compilation because
  Maven Central returns HTTP 403 in this environment; no test pass is claimed.

## Corrective follow-up — scanner interface restoration

The formatting pass exposed a defect in its import-grouping helper: the original
single-line `FoundationRepositoryScanner` declaration was dropped, leaving only
its package statement. Restored the public scanner abstraction with its `scan`
and `isScanning` contracts, added documentation, and checked all Java sources to
confirm no other source file contains only a package declaration. A dependency-
free `javac` compilation of the scanner interface and its result record passed.

## Corrective follow-up — profile form binding

The profile form failed during Thymeleaf rendering because `ProfileDraft` exposed
public fields but not JavaBean accessors. Spring's form binding requires readable
and writable bean properties for every `th:field`. Converted the form DTO to
private validated fields with matching getters and setters, updated profile
serialization to use those accessors, and restored static imports that the prior
formatting helper had removed from the tests. Added JavaBeans introspection
coverage for every template-bound property and an MVC test that renders
`GET /profiles/new` as an administrator.

Validation performed:

* A dependency-free `javac`/`java.beans.Introspector` harness verified that all
  twelve fields referenced by the Thymeleaf form have matching readable and
  writable JavaBean methods.
* `clang-format --dry-run --Werror` and `git diff --check` passed.
* `mvn -q -f admin-ui/pom.xml test` remains blocked during parent POM resolution
  by this environment's HTTP 403 response from Maven Central. The new MVC test
  was therefore added but not executed here; the supplied Windows log confirms
  that the application itself starts and Flyway V1 applies successfully.

## Corrective follow-up — profile select rendering and complete test launcher

Thymeleaf's Spring `th:field` processor requires each nested `<option>` to have
an explicit `value` or `th:value`; visible option text is not used as an implicit
value. Added explicit values to the AlmaLinux, Java, and SQL Server selects and a
template contract test that rejects value-less options. Added
`run-all-tests.cmd`, which runs Maven's standard `test` lifecycle so every
`*Test` class is compiled and executed in one command, preserves the exit code,
and points to Surefire reports. Documented both command-line and IntelliJ ways to
run the complete suite.

Validation performed:

* A static template check confirmed all six profile `<option>` elements have
  explicit values.
* `clang-format --dry-run --Werror`, `prettier --check`, and
  `git diff --check` passed.
* `mvn -q -f admin-ui/pom.xml test` was invoked as the complete-suite command,
  but this environment still receives HTTP 403 while resolving the Spring Boot
  parent from Maven Central. No Maven test pass is claimed here.

## Corrective follow-up — profile editor validation UX

Rebuilt the profile editor into aligned responsive sections with deliberately
sized text, version, numeric, and select controls. Added concise examples and
field guidance, a focusable error summary listing every validation message,
red invalid borders, and an inline error beneath each editable field. Added
explicit Bean Validation messages and a cross-field form validator so OS/SQL
compatibility and VM/SQL memory failures are attached to the relevant controls
instead of surfacing as a generic save failure. Regression coverage now checks
the cross-field errors, error markup for all twelve controls, invalid MVC form
submission, and successful form rendering.

Visual review could not be captured in this Linux environment because no browser
or HTML screenshot engine is installed and Maven Central remains unavailable for
starting the application. Responsive CSS and template structure were inspected
statically; rendered review on Windows remains required before claiming visual
acceptance.

Validation performed:

* Static template checks confirmed every field has `th:field` plus an inline
  `th:errors` target, the error summary is present, and every option has a value.
* `clang-format --dry-run --Werror`, `prettier --check`, and
  `git diff --check` passed.
* `mvn -q -f admin-ui/pom.xml test` remains blocked during parent resolution by
  Maven Central HTTP 403 in this environment. The new unit and MVC regressions
  were added but not executed here.
