# Windchill Admin Foundation Image Builder POC

This repository is a proof-of-concept (POC) Admin package generator for creating reusable VirtualBox/Vagrant foundation images. A source **profile** selects the guest operating system, Java release, VM resources, and database provider. `Generate-Package.ps1` turns that profile and the runtime templates into a self-contained **generated package** that an infrastructure or Windchill administrator can run on a Windows host without Git.

The primary POC path builds AlmaLinux 9.6 or later, Amazon Corretto 21, and Microsoft SQL Server 2022 Developer Edition for a future Windchill 13.1.2.0 development environment. A second example profile models Windchill 12.1.2.0 with AlmaLinux 8.6 or later, Corretto 11, and SQL Server 2019 Developer Edition.

> **POC and certification warning:** AlmaLinux is used as a RHEL-compatible technical test guest. This repository does not establish PTC certification, Microsoft certification, production support, security approval, or organizational approval for either profile. Validate every combination against current vendor matrices and local policy.

## What this project does—and does not do

It does:

- generate a provider-specific Admin build package and ZIP;
- create and provision a VirtualBox VM through Vagrant;
- install profile-selected Java and Microsoft SQL Server from Linux repositories;
- validate SQL Server configuration and a temporary database operation;
- sanitize selected transient guest state, reboot-check SQL Server, package a `.box`, and publish artifacts to a mock shared repository.

It does **not** install Windchill, run PSI, create a Windchill database or users, certify the platform, expose SQL Server publicly, or implement a production credential lifecycle. The later Developer workflow is expected to create Windchill-specific database objects and rotate or replace the POC database credential.

## Documentation entry point

Use this README to choose the right chapter; keep it open as the documentation index.

| Chapter | Use it for |
| --- | --- |
| [01 — Concepts and architecture](docs/01-concepts-and-architecture.md) | Host/guest boundaries, generator versus generated package, provider dispatch, stages, data flow, sanitization, and POC limits. |
| [02 — Admin build procedure](docs/02-admin-build-procedure.md) | End-to-end operator runbook: prerequisites, tests, generation, secrets, build, monitoring, resume, success, and cleanup. |
| [03 — Vagrant, box, and VirtualBox operations](docs/03-box-usage-and-ssh.md) | Beginner mental model, environment lifecycle commands, SSH, box catalog management, and safe VirtualBox diagnostics. |
| [04 — Profiles and new Windchill versions](docs/04-profiles-and-new-windchill-versions.md) | Profile selection, every field, validation rules, version policy, and creating or maintaining profiles/providers. |
| [05 — Monitoring and troubleshooting](docs/05-troubleshooting.md) | Live monitoring, host/guest logs, decision tree, common errors, and resume-versus-rebuild guidance. |
| [06 — Security and credentials](docs/06-security-and-credentials.md) | `secrets.json`, password rules, transfer/setup behavior, sanitization limits, leak response, and credential rotation. |
| [07 — Artifacts and success validation](docs/07-artifacts-and-success-validation.md) | Definitive success criteria, output locations, checksums, manifests, and manual second-VM validation. |
| [08 — Command reference](docs/08-command-reference.md) | Concise, task-oriented commands with required working directories and cautions. |
| [09 — Glossary](docs/09-glossary.md) | Definitions for Vagrant, project, profile, image, and certification terms. |
| [10 — Foundation Manager Admin UI](docs/10-foundation-manager-admin-ui.md) | Web administration architecture, deployment, security, repositories, profiles, and troubleshooting. |

### Recommended reading order

- **First-time administrator:** 01 → 02 → 03 → 06 → 07. Use 05 if a step fails.
- **Experienced operator:** 02, then 07; keep 05 and 08 nearby.
- **Profile maintainer:** 01 → 04 → 06 → 07, then run the repository tests.
- **Troubleshooting-only user:** start with 05, use 08 for commands, and consult 03 for Vagrant state.

## Prerequisites summary

The Windows build host needs PowerShell 7+, Vagrant, a Vagrant-compatible Oracle VirtualBox installation (including `VBoxManage`), enabled hardware virtualization, enough RAM/disk for the selected profile, and guest-accessible package repositories. Vagrant and VirtualBox are separate installations. The generated SQL Server package downloads database software inside the guest; no Oracle or SQL Server installer media is needed on the host. Verify the complete checklist in [02 — Admin build procedure](docs/02-admin-build-procedure.md) before starting.

## End-to-end workflow

```text
Install and verify prerequisites
    ↓
Select or create a profile
    ↓
Generate package and verify ZIP checksum
    ↓
Extract package
    ↓
Create and protect secrets.json
    ↓
Start build from the extracted package
    ↓
Monitor the copied build directory and guest stages
    ↓
Validate, sanitize, and reboot-check the VM
    ↓
Package and publish the generated foundation box
    ↓
Add the box and validate a separate Vagrant environment
    ↓
Destroy test/build VMs and remove retained secrets when no longer needed
```

## Active POC path

| Area | Active value |
| --- | --- |
| Windchill target metadata | `13.1.2.0` |
| Guest | AlmaLinux 9, minimum 9.6; later 9.x accepted |
| Java | Amazon Corretto 21 |
| Database | SQL Server 2022 Developer on Linux, port 1433 |
| SQL Server minimum | `16.0.4100.1` (CU10 baseline for RHEL 9) |
| VM | VirtualBox, managed by Vagrant; 6 CPUs, 12,288 MB RAM, 250 GB virtual disk |
| Compatibility status | `POC_NOT_CERTIFIED` |

`SQLSERVER` is the only complete provider. `ORACLE` is recognized but rejected as `DISABLED_FOR_CURRENT_POC`; it requires approved Oracle base media, OPatch, and an approved 19c RU before future enablement.

## Quick command map

Run repository commands from the **source repository root**:

```powershell
pwsh .\Invoke-Tests.ps1
pwsh .\Generate-Package.ps1 -ProfilePath .\profiles\windchill-13.1.2-sqlserver.json -OutputDirectory .\output -Force
```

After extracting the generated ZIP, run package commands from the **extracted package directory**:

```powershell
Copy-Item .\secrets.example.json .\secrets.json
# Edit secrets.json without printing its value.
pwsh .\Start-Foundation-Build.ps1
```

A failed start prints exact log, resume, and cleanup commands. For a known recoverable failure, run the resume command from the extracted package directory:

```powershell
pwsh .\Resume-Foundation-Build.ps1 -BuildDirectory 'C:\WindchillFoundationPOC\Builds\<build-name>'
```

To discard a project build VM safely, prefer the cleanup launcher over deleting its directory:

```powershell
pwsh .\Clean-Foundation-Build.ps1 -BuildDirectory 'C:\WindchillFoundationPOC\Builds\<build-name>'
```

The complete procedure, expected filenames, and validation steps are in [02 — Admin build procedure](docs/02-admin-build-procedure.md) and [07 — Artifacts and success validation](docs/07-artifacts-and-success-validation.md).


## Windchill Foundation Manager Admin UI

The additive `admin-ui/` application provides authenticated inventory, safe metadata downloads, generator-compatible profile forms, repository settings, user administration, and audits. It builds as an executable Java 21 JAR and does not change or become a dependency of package generation or Vagrant. See [chapter 10](docs/10-foundation-manager-admin-ui.md) and [`admin-ui/README.md`](admin-ui/README.md).
