# 04 — Profiles and new Windchill versions

## Purpose

Profiles are source JSON documents that select package metadata and runtime settings. Use this guide to select an existing profile or create a new one without confusing generator-supported values with certified or tested combinations.

## Existing profiles

| File | Windchill metadata | Guest | Java | SQL Server | Status |
| --- | --- | --- | --- | --- | --- |
| `profiles/windchill-13.1.2-sqlserver.json` | 13.1.2.0 | AlmaLinux 9.6+ | Corretto 21 | 2022 Developer, RHEL 9 repo, minimum `16.0.4100.1` | Active POC path; `POC_NOT_CERTIFIED`. |
| `profiles/windchill-12.1.2-sqlserver.json` | 12.1.2.0 | AlmaLinux 8.6+ | Corretto 11 | 2019 Developer, RHEL 8 repo, minimum `15.0.4003.23` | Example POC; `POC_NOT_CERTIFIED`. |

AlmaLinux is a RHEL-compatible POC guest, not a certification claim. Before approving a profile, independently check the applicable PTC Software Matrices, Microsoft platform support, Java support, VirtualBox/Vagrant compatibility, and organizational standards.

## Validation layers and their limits

- `schemas/foundation-profile.schema.json` describes required shape and many allowed values.
- `Generate-Package.ps1` performs runtime checks for required top-level/provider fields, SQL release/edition/repository matching, package policy, and minimum product version.
- Guest stages validate the resolved AlmaLinux and SQL Server versions during a real build.
- The generator currently parses JSON with `ConvertFrom-Json`; it does **not** invoke a general JSON Schema validator. Treat the schema as a contract and run an external Draft 2020-12 validator in CI when available.

A value can be schema-allowed without being POC-tested or vendor-certified.

## Field reference

### Profile metadata and target

| JSON path | Type / required | Allowed/example | Consumer and operational effect |
| --- | --- | --- | --- |
| `profileId` | String, required, nonempty | `windchill-13.1.2-foundation-sqlserver` | Generator requires it; use a unique stable identifier. It is retained in `config.json` but not used for artifact naming. |
| `displayName` | String, required, nonempty | Human-readable name | Retained in generated configuration for operators. |
| `windchillVersion` | String, required | `13.1.2.0` | Generator strips a trailing `.0` for package name. Launcher uses the first six characters for box/publication labels; keep the current `major.minor.maintenance.0` convention. |
| `compatibilityStatus` | String, required | Only `POC_NOT_CERTIFIED` | Enforced by schema/generator and recorded in manifest. |
| `provider` | String, required | Only `virtualbox` | Selects hypervisor; enforced by generator. This is distinct from `database.provider`. |
| `artifactVersion` | String, required, nonempty | `0.1.0` | Included in package name, box name, and mock publication path. No semantic-version parser is applied. |

### Guest OS and base box

| JSON path | Type / required | Allowed/example | Consumer and operational effect |
| --- | --- | --- | --- |
| `baseOperatingSystem.distribution` | String, required | Only `AlmaLinux` | Stage 01 requires `/etc/os-release` ID `almalinux`. |
| `.majorVersion` | String, required | `8` or `9` | Stage 01 exact-major check; box filename; must numerically match SQL `repositoryMajorVersion`. |
| `.minimumMinorVersion` | Integer, required, minimum 6 | `6` | Stage 01 rejects a lower resolved minor. |
| `.allowLaterMinorVersions` | Boolean, required | `true` in supplied profiles | Present in schema/config, but current stage logic always accepts later minors and does not read this flag. Do not set `false` expecting exact-minor enforcement. |
| `.vagrantBox` | String, required, nonempty | `almalinux/9` | Vagrant `config.vm.box`; may trigger download/registration. |
| `.vagrantBoxVersion` | String, required; may be empty | `""` or exact catalog version | Nonempty value becomes `config.vm.box_version`; empty means Vagrant selects its available/current compatible version. |

A general box name can resolve to a later allowed minor. The guest check—not the box name—decides whether actual `/etc/os-release` meets the profile minimum.

### VM resources

The schema requires these fields but allows additional `vm` properties. Only listed consumed fields affect the current Vagrantfile.

| JSON path | Type / required | Example | Consumer/effect |
| --- | --- | --- | --- |
| `vm.name` | Required | `wc131-foundation-sqlserver-build` | VirtualBox VM name and timestamped build-directory prefix. Keep unique when running concurrent builds. |
| `vm.hostname` | Required | `wc131-sql-foundation` | Guest hostname set by Vagrant and stage 01. |
| `vm.cpus` | Required | `6` | VirtualBox CPU count. No numeric bounds are enforced by schema. |
| `vm.memoryMb` | Required | `12288` | VirtualBox RAM in MB; SQL `maxMemoryMb` must leave memory for OS/other processes, but no cross-field check exists. |
| `vm.primaryDiskGb` | Required | `250` | Vagrant primary virtual disk size in GB. |
| `vm.headless` | Required | `true` | `true` disables VirtualBox GUI and stage 01 targets non-graphical boot. |

### Java

The schema requires the fields and allows additional Java properties. Stage 02 consumes only `majorVersion`, `installationDirectory`, and `javaHomeSymlink`.

| JSON path | Type / required | Example | Consumer/effect |
| --- | --- | --- | --- |
| `java.vendor` | Required | `Amazon Corretto` | Descriptive today; installer is hardwired to Corretto regardless of this string. |
| `java.majorVersion` | Required | `21` or `11` | Builds package name `java-<major>-amazon-corretto-devel`. Availability is confirmed only during guest installation. |
| `java.installationDirectory` | Required | `/opt/java` | Stage 02 creates this directory. |
| `java.javaHomeSymlink` | Required | `/opt/java/current` | Symlink to resolved RPM Java home and value exported by `/etc/profile.d/windchill-java.sh`. |
| `java.downloadAutomatically` | Required | `true` | Descriptive today; current stage always downloads/configures Corretto repositories and does not branch on this value. |

Changing vendor or disabling downloads requires implementation changes, not only a profile edit.

### Database provider

| JSON path | Type / required | Allowed/example | Consumer/effect |
| --- | --- | --- | --- |
| `database.provider` | String, required | `SQLSERVER`, `ORACLE` | Provider dispatch. Generator/Vagrant recognize Oracle but reject it as disabled. Only SQL Server can generate/run. |
| `database.profileId` | String, required, nonempty | `sqlserver-2022-developer-linux` | Descriptive provider profile identity retained in config. |
| `database.sqlServer` | Object, conditionally required | Required only for `SQLSERVER` | SQL provider settings; Oracle object must be absent. |
| `database.oracle` | Object, conditionally required | Requires status/reason | Schema contract for future work; generator currently rejects every Oracle profile. |

### SQL Server settings

All fields are required and unknown SQL Server properties are rejected by the schema.

| JSON path below `database.sqlServer` | Type / allowed value | Consumer, validation, and effect |
| --- | --- | --- |
| `majorVersion` | String: `2019` or `2022` | Selects Microsoft repository and expected product major (`15` or `16`). Schema pairs 2019 with RHEL 8 and 2022 with RHEL 9. |
| `edition` | String: only `Developer` | Passed as `MSSQL_PID`; validation requires resolved edition text to contain it. Developer is for development/test, not production use. |
| `installationSource` | String: only `MICROSOFT_PACKAGE_REPOSITORY` | Install stage requires it; offline media is unsupported. |
| `repositoryPlatform` | String: only `rhel` | Contract/validation metadata; repository URL is constructed for RHEL. |
| `repositoryMajorVersion` | Integer: `8` or `9` | Constructs Microsoft URLs. Generator requires it to equal guest major; schema pairs 2019→8 and 2022→9. |
| `packageVersionPolicy` | `LATEST_AVAILABLE` or `PINNED` | `LATEST_AVAILABLE` installs `mssql-server`; `PINNED` installs `mssql-server-<pinnedPackageVersion>`. |
| `pinnedPackageVersion` | String; required field | Must be nonempty when policy is `PINNED`; otherwise supplied profiles use `""`. Exact syntax must match repository package availability. |
| `minimumProductVersion` | Four-part string, major 15/16 | SQL query result must meet it. Generator minimums: 2019 `15.0.4003.23`; 2022 `16.0.4100.1`. It is not derived from RPM text. |
| `port` | Integer: only `1433` | Configures/listens/validates locally. Vagrantfile does not forward it publicly. |
| `enableAgent` | Boolean | Configuration sets Linux SQL Agent and Agent XPs; validation enforces when `true`. Configuration currently enables Agent XPs unconditionally even if `false`, so `false` is not a fully implemented disable path. |
| `enableContainedDatabaseAuthentication` | Boolean | Required, but current SQL configuration always enables and validation always requires contained authentication; treat `true` as the only operational value. |
| `createWindchillDatabase` | Boolean: only `false` | Enforces foundation boundary. Validation creates/drops only `FoundationValidation`. |
| `maxMemoryMb` | Integer ≥1024 | Configures/validates SQL max server memory. Keep below guest RAM. |
| `dataDirectory` | String | Required profile metadata, expected standard `/var/opt/mssql/data`; current scripts do not relocate/configure from this value. |
| `logDirectory` | String | Required metadata; current scripts do not relocate from it. |
| `backupDirectory` | String | Required metadata; current scripts do not create/configure it. |

### Host paths and publication

Every field is schema-required; unknown path fields are rejected.

| JSON path | Current consumption |
| --- | --- |
| `paths.defaultHostRoot` | Descriptive only in current runtime. |
| `paths.mediaDirectory` | Descriptive/legacy provider planning; SQL Server does not need host media. |
| `paths.cacheDirectory` | Descriptive only; no current package cache uses it. |
| `paths.buildDirectory` | **Active:** start launcher creates timestamped build directories here. |
| `paths.outputDirectory` | Descriptive in generated runtime; generator uses its own mandatory `-OutputDirectory`, not this field. |
| `paths.mockRepositoryDirectory` | **Active:** launcher publishes beneath `Foundations\wc-<label>\<artifactVersion>\virtualbox\sqlserver`. |

Use absolute Windows paths. Paths with spaces are generally handled with `-LiteralPath`/quoted arguments, but validate through tests and a real build because external Vagrant/VirtualBox behavior is outside PowerShell path handling.

## Annotated example (JSONC, not directly runnable JSON)

The comments below make this **JSONC illustration** invalid as strict JSON. Copy an existing `.json` profile for real use.

```jsonc
{
  "profileId": "windchill-13.1.2-foundation-sqlserver", // unique identity
  "windchillVersion": "13.1.2.0",                      // drives labels
  "compatibilityStatus": "POC_NOT_CERTIFIED",          // only allowed status
  "provider": "virtualbox",                            // only hypervisor
  "artifactVersion": "0.1.0",                          // package/box version
  "baseOperatingSystem": {
    "distribution": "AlmaLinux",
    "majorVersion": "9",
    "minimumMinorVersion": 6,
    "allowLaterMinorVersions": true,
    "vagrantBox": "almalinux/9",
    "vagrantBoxVersion": ""                            // empty = not pinned
  },
  "java": { "vendor": "Amazon Corretto", "majorVersion": 21 },
  "database": {
    "provider": "SQLSERVER",
    "sqlServer": {
      "majorVersion": "2022",
      "repositoryMajorVersion": 9,
      "packageVersionPolicy": "LATEST_AVAILABLE",
      "pinnedPackageVersion": "",
      "minimumProductVersion": "16.0.4100.1",
      "createWindchillDatabase": false
    }
  }
}
```

This excerpt omits required fields; it explains relationships only.

## `LATEST_AVAILABLE` versus `PINNED`

Use `LATEST_AVAILABLE` for exploratory POC builds that should consume the repository's current CU. Record the resolved package/product version from the final manifest because two runs may differ.

Use `PINNED` only after confirming the exact RPM version is still available and approved. Set both:

```json
"packageVersionPolicy": "PINNED",
"pinnedPackageVersion": "<exact-repository-package-version>"
```

A pin improves reproducibility but can fail when repositories remove packages. `minimumProductVersion` remains an independent effective-product gate and must not be lowered below generator baselines.

## Creating a new profile

1. **Copy the closest profile** in the source repository:
   ```powershell
   Copy-Item .\profiles\windchill-13.1.2-sqlserver.json .\profiles\windchill-<version>-sqlserver.json
   ```
2. Follow filename convention `windchill-<version-label>-<lowercase-provider>.json`.
3. Assign unique `profileId` and clear `displayName`.
4. Update `windchillVersion` while preserving label assumptions.
5. Select AlmaLinux 8 or 9 and matching base box/minimum minor.
6. Select Corretto major only after checking package availability and Windchill compatibility.
7. Keep `database.provider` `SQLSERVER` unless implementing a new provider in code.
8. Select supported SQL release and matching RHEL repository major.
9. Choose package policy/pin and valid minimum product version.
10. Review CPU, guest RAM, SQL memory, virtual disk, hostname, and VM name.
11. Increment `artifactVersion` when distributing a changed foundation definition.
12. Review build and publication paths for the target host.
13. Parse strict JSON:
    ```powershell
    Get-Content .\profiles\windchill-<version>-sqlserver.json -Raw | ConvertFrom-Json -Depth 100 | Out-Null
    ```
14. Run `pwsh .\Invoke-Tests.ps1` from the source repository root.
15. Generate into a temporary output and inspect `config.json`, package name, selected provider files, and absence of `secrets.json`/Oracle provider files.
16. Run a full VM integration build where Vagrant, VirtualBox, network, memory, and disk are available.
17. Manually validate a second VM from the generated box.
18. Document actual resolved versions and distinguish POC-tested, vendor-certified, and organizationally approved status.

## Adding a future database provider

A profile enum alone is insufficient. A maintainer must implement provider install/configure/validate/sanitize scripts, define provider-specific schema and generator validation, update generated-package completeness/filtering, secret shape and handling, manifests/reports, launch/reboot validation, artifact naming/publication, sanitization, docs, static tests, and a full integration build. Oracle source scaffolding is not a completed provider.

## Profile change checklist

- [ ] Strict JSON parses.
- [ ] Required schema fields are present; unsupported extra fields are avoided.
- [ ] OS major equals SQL repository major.
- [ ] SQL release/repository combination is generator-supported.
- [ ] Minimum product version meets generator baseline.
- [ ] Java package exists and is appropriate for intended Windchill target.
- [ ] SQL memory is below guest memory.
- [ ] VM and host have adequate resources.
- [ ] Package/artifact version is intentionally selected.
- [ ] Paths are valid absolute Windows destinations.
- [ ] Certification/approval claims are not inferred from generation success.
- [ ] Tests, package inspection, full build, and second-VM validation are recorded separately.
