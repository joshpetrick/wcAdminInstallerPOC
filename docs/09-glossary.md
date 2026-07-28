# 09 — Glossary

| Term | Meaning in this project |
| --- | --- |
| **Base box** | Reusable upstream Vagrant template selected by `baseOperatingSystem.vagrantBox`, such as `almalinux/9`. |
| **Build directory** | Timestamped private working copy under profile `paths.buildDirectory`; contains the Vagrant environment, logs, outputs, and copied secrets. |
| **Build VM** | VirtualBox VM created from the generated package to produce the foundation box. |
| **Certified platform** | A combination explicitly listed/supported by applicable vendors under their terms. A passing POC is not certification. |
| **Extracted package** | Directory produced by expanding the generated package ZIP; operator adds `secrets.json` and starts the build here. |
| **Foundation box** | Project-generated `.box` containing AlmaLinux, Java, and clean configured SQL Server, but no Windchill database/application. |
| **Foundation manifest** | JSON evidence recording resolved guest OS and database metadata plus `POC_NOT_CERTIFIED`. |
| **Generated package** | Self-contained provider-specific runtime assembled by `Generate-Package.ps1`; includes launchers/scripts/config but no populated secret. |
| **Guest** | AlmaLinux operating system running inside the VirtualBox VM. |
| **Host** | Windows computer running PowerShell, Vagrant, and VirtualBox. |
| **Mock shared repository** | Provider-aware local Windows publication tree below `paths.mockRepositoryDirectory`; simulates an artifact share. |
| **POC** | Proof of concept: technical validation, not production certification or support approval. |
| **Profile** | Strict JSON source configuration selecting target metadata, guest, resources, Java, database provider/settings, and paths. |
| **Provider (database)** | Pluggable database implementation selected by `database.provider`; SQL Server is active, Oracle disabled. |
| **Provider (Vagrant)** | Hypervisor backend used by Vagrant; this project supports `virtualbox`. |
| **Provisioner / provisioning stage** | Shell script Vagrant runs in the guest to prepare, install, configure, validate, or sanitize. |
| **Rebuild** | Destroy an untrusted/failed build VM and create a new build from a regenerated or corrected package. |
| **Registered box / box catalog** | Reusable boxes stored by Vagrant locally; separate from any VM created from them. |
| **Resume** | Project launcher operation that runs `vagrant provision`, skips successful marked stages, then completes reboot/package/publication. Distinct from Vagrant's `resume` of a suspended VM. |
| **Sanitization** | Removal of selected temporary setup material, histories, caches, and machine identity before packaging; not a complete production hardening process. |
| **Secrets file** | Private `secrets.json` in extracted/build directories containing provider credential; never part of source profile/generated ZIP/publication. |
| **Source repository** | This project source tree containing generator, profiles, templates, schemas, tests, and docs. |
| **Vagrant environment** | Directory containing `Vagrantfile` and `.vagrant` metadata that identifies/manages one VM. |
| **Vagrant box** | Archive/template format used to create Vagrant environments; not itself a running VM. |
