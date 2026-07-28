# 01 — Concepts and architecture

## Purpose and audience

The Admin Foundation Image Builder separates repeatable VM-image creation from a later developer-specific Windchill installation. It is intended for project developers, Windchill administrators, and infrastructure administrators who need to understand what crosses the Windows-host/Linux-guest boundary and what the resulting image proves.

## Generator versus generated package

| Component | Location | Responsibility |
| --- | --- | --- |
| Source repository | A source checkout or downloaded archive | Holds profiles, schemas, package templates, documentation, and tests. |
| Admin package generator | `Generate-Package.ps1` in the source repository | Validates selected profile rules, copies only the active provider runtime, writes `config.json`, creates a ZIP/checksum/report, and never copies a populated `secrets.json`. |
| Generated package | `output\wc-<version>-foundation-build-sqlserver-<artifact-version>\` and matching ZIP by default | Self-contained runtime delivered to the Admin build host. It can run without the source repository or Git. |
| Extracted package | The operator-selected directory where the ZIP is expanded | Contains launchers, `Vagrantfile`, profile-derived `config.json`, scripts, and `secrets.example.json`. |
| Build directory | Timestamped directory below profile `paths.buildDirectory` | A private working copy of the extracted package, including `secrets.json`; this is the Vagrant environment used to create the build VM. |
| Mock shared repository | Profile `paths.mockRepositoryDirectory` plus provider-aware subdirectories | Receives the final box, checksum, manifest, validation reports, and build log. |

The generator is not the VM builder. It assembles a package. `Start-Foundation-Build.ps1` inside that package creates the timestamped build directory and invokes Vagrant there.

## Host and guest boundary

```text
Windows host
├── Source repository
│   └── Generate-Package.ps1 ──creates──> generated ZIP/package
├── Extracted package
│   └── Start-Foundation-Build.ps1 ──copies──> timestamped build directory
├── Vagrant + VirtualBox ──creates/manages──> build VM
└── MockYDrive\Foundations\... <──receives── final artifacts

VirtualBox guest (NAT networking)
├── /vagrant                         shared build-directory files
├── /var/lib/windchill-foundation    stage markers, logs, validation, manifest
├── /opt/java/current                profile-selected Java symlink
├── /opt/mssql                       SQL Server binaries
└── /var/opt/mssql                   SQL Server configuration/system databases
```

Vagrant controls the VM lifecycle from the Windows build directory. VirtualBox supplies the hypervisor. Provisioning shell scripts run as privileged Linux guest operations. The `/vagrant` shared folder exposes the build directory to the guest; consequently the build directory and extracted package must be protected because both may contain `secrets.json`.

## Profile-driven data flow

```text
profiles/*.json
      │
      ├── generator validation
      │      ├── provider/version rules
      │      └── package naming
      ↓
config.json in generated package
      │
      ├── Vagrantfile: base box, CPU, memory, disk, hostname, GUI mode
      ├── common stages: OS and Java
      ├── provider dispatch: install/configure/validate/sanitize
      └── launchers: build path, box name, publication path
      ↓
AlmaLinux + Java + clean SQL Server foundation
      ↓
manifest + validation reports + box + checksum + build log
```

Changing a profile changes a newly generated package; it does not alter a previously generated or already-running environment.

## Database-provider boundary

Generic stage wrappers call `dispatch_provider`, which resolves:

```text
scripts/database-providers/<lowercase-provider>/<action>.sh
```

The conceptual actions are install, configure, validate, and sanitize.

- **`SQLSERVER`: active.** It configures Microsoft RHEL repositories selected from the profile, installs `mssql-server`, `mssql-tools18`, and ODBC packages; runs unattended Developer setup; configures local TCP, Agent, contained authentication, and memory; validates product/version/service/connection/configuration; and performs provider-specific sanitization.
- **`ORACLE`: disabled.** Source scaffolding remains for future work, but the generator rejects Oracle profiles and removes Oracle provider content from SQL Server generated packages. Oracle work requires approved media, OPatch, and RU inputs.

## Build and provisioning lifecycle

The generated `Vagrantfile` runs these stages in order:

| Stage | Purpose | Marker/log in guest |
| --- | --- | --- |
| `01-prepare-linux` | Validate AlmaLinux major/minimum minor, update packages, install common tools, set headless target/hostname. | `stages/01-prepare-linux.done`, `logs/01-prepare-linux.log` |
| `02-install-java` | Configure Corretto repository, install profile Java major, create `JAVA_HOME` profile/symlink. | Corresponding marker/log. |
| `03-install-database` | Dispatch SQL Server repository validation and package/tool installation. | Corresponding marker/log. |
| `04-configure-database` | Validate password, run unattended setup, enable/start service, configure port, Agent, contained authentication, and memory. | Corresponding marker/log. |
| `05-validate-database` | Validate package/executables/service/listener/login/version/edition/settings and create/drop `FoundationValidation`. | Corresponding marker/log. |
| `07-sanitize-foundation` | Remove selected setup files, histories, caches, and machine ID; revalidate SQL Server. | Corresponding marker/log and guest sanitization report. |
| `08-validate-foundation` | Revalidate and copy manifest/reports from guest state to the Windows build directory. | Corresponding marker/log. |

`stage_run` writes a `.done` marker only after success. `vagrant provision` therefore skips successful stages and retries the first incomplete stage. Stage `06-reboot-validation.sh` remains in the package but is not listed in the Vagrantfile. Reboot persistence is instead driven by the host launcher after provisioning: it triggers a guest reboot over SSH, waits for SSH, and checks service enablement/activity, port listening, and local SA authentication.

## Validation, sanitization, packaging, and publication

1. SQL Server validation records the effective product/package version, edition, engine edition, OS version, and check results.
2. Sanitization removes selected transient setup files, package caches, shell histories, and `/etc/machine-id`, while preserving SQL Server system databases and Vagrant SSH access.
3. The launcher reboots and checks SQL Server persistence.
4. Vagrant halts and packages the build VM into a profile-derived `.box`.
5. The launcher copies the `.box`, checksum, manifest, reports, and build log to the mock repository.

Sanitization is intentionally bounded. The generated box does not embed the host `/vagrant` shared-folder content, but the extracted package and build directory still contain `secrets.json` until the operator removes them. See [06 — Security and credentials](06-security-and-credentials.md).

## What remains for a Developer workflow

The foundation deliberately has no Windchill installation, Windchill database, application users, schemas, or sample databases. A later Developer Environment Builder/PSI workflow should:

- create a developer VM from the foundation box;
- rotate or replace the retained POC SQL credential;
- create Windchill database files, users, schemas, and objects;
- install/configure Windchill and developer-specific content;
- apply organizational security, backup, monitoring, and lifecycle controls.

## Architecture and certification boundary

```text
Admin profile
    ↓
Provider-aware generated package
    ↓
Vagrant environment on Windows host
    ↓
VirtualBox build VM (AlmaLinux + Java + SQL Server)
    ↓
Functional validation → sanitization → reboot validation
    ↓
Reusable foundation .box + evidence
    ↓
Mock shared repository
    ↓
Future Developer workflow (not implemented here)
```

A passing POC validates this automation on the exact packages resolved during that run. It is not evidence of PTC certification, Microsoft certification for AlmaLinux, production readiness, or future package compatibility. The manifest records `POC_NOT_CERTIFIED` so downstream consumers retain that limitation.
