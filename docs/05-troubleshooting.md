# 05 — Monitoring and troubleshooting

## Purpose

Use this chapter while a build is running or after a command fails. Begin with the decision tree and preserve the build directory until you decide to resume or clean it.

## Troubleshooting decision tree

```text
Did generated-package prerequisite validation fail?
    → Fix the host prerequisite and rerun; no VM should need recovery.

Did provisioning fail before SQL Server setup (stages 01–03)?
    → Inspect logs, correct transient OS/network/repository issues, and normally resume.

Did SQL Server setup partially complete with bad credentials/settings (stage 04)?
    → Prefer cleanup and a clean rebuild unless state is fully understood.

Did validation fail while SQL Server is healthy (stages 05/08)?
    → Inspect the exact failed condition; resume after a safe correction or rebuild if configuration is untrusted.

Did sanitization/reboot/packaging fail?
    → Preserve artifacts, inspect VM/Vagrant state, and resume only if sanitization and credentials remain trustworthy.

Is VM state unknown, aborted, corrupted, or detached from its build directory?
    → Clean/destroy and rebuild.
```

## Monitor a running build

The original PowerShell window is attached to `Start-Foundation-Build.ps1`; leave it open. A second PowerShell window can safely run read-only commands.

### Host log

**Working directory:** any directory when using an absolute path.

```powershell
Get-Content -Path '<build-dir>\build.log' -Tail 100 -Wait
```

`Ctrl+C` stops only this tail command. The host log captures Vagrant output and prints guest stage summaries.

### Vagrant state and SSH

**Working directory:** exact timestamped build directory containing `Vagrantfile` and `.vagrant`.

```powershell
vagrant status
vagrant ssh
```

Exit SSH without stopping the VM:

```bash
exit
```

### Guest stage logs and read-only diagnostics

```bash
sudo ls -lh /var/lib/windchill-foundation/logs
sudo tail -n 200 /var/lib/windchill-foundation/logs/01-prepare-linux.log
sudo tail -n 200 /var/lib/windchill-foundation/logs/03-install-database.log
sudo tail -n 200 /var/lib/windchill-foundation/logs/04-configure-database.log
sudo tail -n 200 /var/lib/windchill-foundation/logs/05-validate-database.log
sudo systemctl status mssql-server --no-pager
sudo journalctl -u mssql-server -n 200 --no-pager
sudo ss -ltnp
free -h
df -h
ps -ef
java -version
```

Stage 01 (`dnf update`), stage 02 (Java download), stage 03 (SQL Server package download), stage 04 (first SQL Server startup), and box packaging can legitimately take longer. A healthy long operation normally shows changing timestamps, active `dnf`/`rpm`/`sqlservr` processes, disk/network activity, or new journal/log lines. Suspect a hang when no relevant process/output/timestamp changes for an extended period and service/package-manager diagnostics show no progress. Avoid interrupting RPM/DNF transactions merely because console output pauses.

## Standard failure commands

A failed start prints commands with the actual build path:

```powershell
Get-Content -Path '<build-dir>\build.log' -Tail 200
pwsh .\Resume-Foundation-Build.ps1 -BuildDirectory '<build-dir>'
pwsh .\Clean-Foundation-Build.ps1 -BuildDirectory '<build-dir>'
```

Run resume/cleanup from the extracted package directory unless using an absolute launcher path. Never delete the build directory before destroying its Vagrant VM.

---

## `pwsh`, script, or command is not found

### Meaning
PowerShell 7 or a required executable/script is unavailable from the current session/path.

### Likely causes
PowerShell 7 is not installed; an old terminal has stale `PATH`; Windows PowerShell 5.1 is being used; or the current directory is not the source/extracted package.

### Diagnostics
```powershell
$PSVersionTable.PSVersion
Get-Command pwsh,vagrant,VBoxManage -ErrorAction SilentlyContinue
Get-Location
Get-ChildItem .\*.ps1
```

### Corrective action
Install PowerShell 7, reopen the terminal, `cd` to the documented directory, and invoke local scripts with `.\`.

### Resume or rebuild?
Host-only failure: rerun the command. No rebuild unless a VM was already created separately.

### Verification
`pwsh --version` reports 7.x or later and `Test-Path` finds the intended script.

## `VBoxManage` was not found

### Meaning
Vagrant and VirtualBox are separate products; Vagrant exists but the VirtualBox CLI does not.

### Likely causes
VirtualBox is absent, installed in a nonstandard location, or not on `PATH`.

### Diagnostics
```powershell
VBoxManage --version
& 'C:\Program Files\Oracle\VirtualBox\VBoxManage.exe' --version
```

### Corrective action
Install a Vagrant-compatible VirtualBox version, reopen PowerShell, and add its installation directory to `PATH` if needed. The package checker also searches two common full paths.

### Resume or rebuild?
Rerun prerequisites/start. If no VM was created, no cleanup is needed.

### Verification
`pwsh .\Test-Prerequisites.ps1 -ConfigPath .\config.json` passes from the extracted package.

## Hardware virtualization, Hyper-V, or low-memory failure

### Meaning
VirtualBox cannot allocate/launch the configured guest reliably.

### Likely causes
VT-x/AMD-V disabled, a conflicting hypervisor/security policy, or insufficient host RAM for the profile's 12,288 MB guest.

### Diagnostics
```powershell
Get-CimInstance Win32_Processor | Select-Object VirtualizationFirmwareEnabled
Get-CimInstance Win32_ComputerSystem | Select-Object TotalPhysicalMemory
VBoxManage list runningvms
```
Review the VirtualBox VM `VBox.log` through VirtualBox Manager.

### Corrective action
Enable firmware virtualization, close memory-heavy workloads, or coordinate approved Windows hypervisor/security changes. Do not disable enterprise security features without authorization.

### Resume or rebuild?
If VM never booted, retry `vagrant up`; if state is `aborted` or unknown, clean and rebuild.

### Verification
`vagrant up --provider=virtualbox` reaches SSH from the build directory.

## Low disk space or locked Windows files

### Meaning
VM disk growth, package creation, publication, or cleanup cannot write/delete files.

### Likely causes
Insufficient free space, antivirus/indexer locks, an open log/editor handle, or a still-running VM.

### Diagnostics
```powershell
Get-PSDrive -PSProvider FileSystem
vagrant status
Get-Process VirtualBoxVM,VBoxHeadless -ErrorAction SilentlyContinue
```

### Corrective action
Free space on build/mock-repository/VirtualBox-machine volumes; close programs holding files; halt/destroy through Vagrant before deletion.

### Resume or rebuild?
Packaging may be retried after freeing space. Corrupt/partial virtual disks require clean rebuild.

### Verification
The target volume has adequate free space and cleanup completes without locked-file errors.

## Invalid JSON in a profile or secrets file

### Meaning
PowerShell/JQ cannot parse the file, or required shape/value checks fail.

### Likely causes
Comments/trailing commas, bad backslash escaping, missing braces, wrong provider, empty/placeholder password, or unsupported profile value.

### Diagnostics
```powershell
Get-Content '<file.json>' -Raw | ConvertFrom-Json -Depth 100 | Out-Null
```
Do not print `secrets.json` into shared logs.

### Corrective action
Restore strict JSON from the nearest example. Profiles do not allow JSON comments; the annotated docs example is explicitly JSONC only.

### Resume or rebuild?
Before stage 04, correct and restart/resume as appropriate. If a bad password reached partial SQL setup, clean rebuild.

### Verification
Parsing succeeds and launcher validation proceeds without exposing the value.

## Incorrect working directory or paths containing spaces

### Meaning
Vagrant cannot find the intended `Vagrantfile`, or a command resolves the wrong relative path.

### Likely causes
Running environment commands outside the build/test directory, or failing to quote a path.

### Diagnostics
```powershell
Get-Location
Test-Path .\Vagrantfile
Resolve-Path '<path with spaces>'
```

### Corrective action
Use `Set-Location '<exact-path>'`, quote every path, and prefer `-LiteralPath` in PowerShell examples.

### Resume or rebuild?
Usually rerun from the correct directory; do not create a second accidental environment.

### Verification
`vagrant status` shows the expected VM name/state.

## DNS, proxy, HTTPS, TLS inspection, or repository failure

### Meaning
The guest cannot reach AlmaLinux, Corretto, or Microsoft package endpoints. Stage 03 explicitly reports Microsoft endpoint failures.

### Likely causes
DNS outage, blocked port 443, required proxy, untrusted TLS-inspection CA, repository outage, or package unavailable for the configured release.

### Diagnostics
Host:
```powershell
Resolve-DnsName packages.microsoft.com
Test-NetConnection packages.microsoft.com -Port 443
```
Guest (from build directory via `vagrant ssh`):
```bash
getent hosts packages.microsoft.com
curl -Iv https://packages.microsoft.com/
sudo dnf repolist
```

### Corrective action
Restore approved DNS/proxy/CA/repository access. Confirm profile `repositoryMajorVersion` matches guest major and SQL release. The repository has no proxy profile fields, so environment-specific proxy support must be arranged externally.

### Resume or rebuild?
Normally resume when failure occurred in stages 01–03 before partial database configuration.

### Verification
Endpoint HEAD/download and `dnf repolist` succeed, then the failed stage completes.

## SQL Server package unavailable or `unixODBC` conflict

### Meaning
DNF reached repositories but could not resolve SQL Server/tools dependencies.

### Likely causes
Unavailable pin, wrong release/repository pair, metadata issue, or AlmaLinux/Microsoft `unixODBC` version conflict.

### Diagnostics
```bash
sudo dnf list --showduplicates mssql-server
sudo dnf list --showduplicates mssql-tools18 unixODBC unixODBC-devel
```

### Corrective action
Use a supported profile pair (2019/RHEL 8 or 2022/RHEL 9), correct an unavailable pin, refresh metadata, and regenerate if the package lacks the provider's `--allowerasing` tools install.

### Resume or rebuild?
Resume when stage 03 failed before setup. Rebuild if package state is inconsistent.

### Verification
`rpm -q mssql-server mssql-tools18 unixODBC unixODBC-devel` succeeds.

## `xargs: {}: No such file or directory` or `sqlcmd` not found

### Meaning
An older package used unsafe tools-path resolution, or tools installation is incomplete.

### Likely causes
Stale generated package or missing `/opt/mssql-tools18/bin/sqlcmd`.

### Diagnostics
```bash
ls -l /opt/mssql-tools18/bin/sqlcmd
/opt/mssql-tools18/bin/sqlcmd -?
rpm -q mssql-tools18
```

### Corrective action
Regenerate from current source; it resolves and executes the tool path directly. Reinstall tools only after diagnosing DNF state.

### Resume or rebuild?
Resume if SQL setup has not begun; otherwise assess stage 04 state.

### Verification
`sqlcmd -?` via its absolute path returns help.

## SQL Server password rejected

### Meaning
Launcher complexity validation or unattended SQL setup rejected `saPassword`.

### Likely causes
Empty/placeholder value, fewer than 12 characters, missing character class, prohibited/weak content, malformed JSON, or a different credential already initialized partial setup.

### Diagnostics
Review structure locally without copying the real value. Launcher requires uppercase, lowercase, number, and symbol. Guest setup logs may explain rejection but must not be copied with credentials.

### Corrective action
Replace with a new unique POC credential meeting rules. Never paste it in a shell command, ticket, screenshot, or log.

### Resume or rebuild?
If stage 04 attempted setup, prefer clean rebuild; changing the file does not reliably reset an initialized instance.

### Verification
A clean stage 04 reaches `Waiting for SQL Server...` and local authentication succeeds.

## Stage 04: port 1433, startup, or apparent pause

### Meaning
SQL setup/configuration is starting/restarting and waiting up to configured timeouts; a stale package may redundantly set an already-used port.

### Likely causes
SQL already listens on 1433, service startup is slow/failing, low memory, bad credential, or another guest process owns the port.

### Diagnostics
```bash
sudo systemctl status mssql-server --no-pager
sudo journalctl -u mssql-server -n 200 --no-pager
sudo ss -ltnp | grep 1433
```

### Corrective action
Current script skips redundant port assignment when SQL already owns default 1433. Diagnose service/journal/memory before changing ports; profile/schema require 1433.

### Resume or rebuild?
Resume only if setup completed cleanly and service state is understood. Partial/bad setup: rebuild.

### Verification
Service is enabled/active and a local 1433 listener appears.

## SQL Server version is below profile minimum

### Meaning
Effective `SERVERPROPERTY('ProductVersion')` is below `minimumProductVersion`, or product major does not match configured SQL release.

### Likely causes
Obsolete pinned RPM, repository snapshot, or mismatched profile.

### Diagnostics
Use protected local authentication; do not place password on command line. Review `foundation-manifest.json` if produced and repository package versions.

### Corrective action
Use `LATEST_AVAILABLE` or an approved newer pin. SQL Server 2022 requires at least `16.0.4100.1`; 2019 profile requires at least `15.0.4003.23`.

### Resume or rebuild?
Clean rebuild with corrected package selection.

### Verification
Stage 05 records a passing resolved product version in the manifest.

## Stage 05/08 SQL Server Agent or Agent XPs failure

### Meaning
Validation cannot prove Linux Agent configuration through `mssql.conf` or SQL `Agent XPs`.

### Likely causes
Missing/false `[sqlagent] enabled`, stale generated scripts, failed restart, or Agent XPs not enabled.

### Diagnostics
```bash
sudo /opt/mssql/bin/mssql-conf get sqlagent.enabled
sudo sed -n '/^\[sqlagent\]/,/^\[/p' /var/opt/mssql/mssql.conf
# Run sqlcmd interactively/protected; query sys.configurations for Agent XPs.
```

### Corrective action
Regenerate current package. For diagnosis only, set Agent and restart; normal deliverables should be produced by scripted configuration, not undocumented manual repair.

### Resume or rebuild?
Resume after a fully understood safe correction; prefer clean rebuild for distributable evidence.

### Verification
Stage validation accepts persisted Agent setting or effective Agent XPs and reports PASS.

## Validation stage fails or reports `vagrant up failed`

### Meaning
Vagrant is propagating a nonzero guest validation result; it is not necessarily a Vagrant engine failure.

### Likely causes
Missing package/tool, inactive service, no listener/login, wrong version/edition, contained authentication/memory/Agent mismatch, or temporary DB create/drop failure.

### Diagnostics
Inspect `build.log`, exact stage log, service journal, and generated reports. Stage 05 does not create a Windchill database; it creates and drops only `FoundationValidation`.

### Corrective action
Correct the exact failed gate. Do not bypass validation to package an unknown image.

### Resume or rebuild?
Healthy service with one understood correctable setting may resume; credential/configuration/corruption uncertainty requires rebuild.

### Verification
Stages 05 and 08 finish and `FoundationValidation` is absent.

## Oracle media appears in a SQL Server package

### Meaning
Package was generated from stale/incorrect templates or wrong provider output.

### Likely causes
Old ZIP, manually copied Oracle files, or non-current generator.

### Diagnostics
```powershell
Get-Content .\config.json -Raw | ConvertFrom-Json | Select-Object -ExpandProperty profile
Test-Path .\scripts\database-providers\oracle
```

### Corrective action
Generate from a SQL Server profile with current source. Generated SQL Server packages must omit Oracle provider files/media checks.

### Resume or rebuild?
Do not use that package; regenerate and clean rebuild.

### Verification
Package name includes `sqlserver`, provider is `SQLSERVER`, and Oracle provider path is absent.

## Reboot, SSH, or shared-folder failure after sanitization

### Meaning
Provisioning may have completed, but host reboot validation cannot reconnect, or an old `vagrant reload` path attempts to remount missing `vboxsf` Guest Additions.

### Likely causes
Stale package, slow reboot, SSH forwarding issue, machine identity cleanup interaction, or incompatible/missing Guest Additions.

### Diagnostics
From build directory:
```powershell
vagrant status
vagrant ssh
vagrant ssh-config
```
Inspect VirtualBox logs and `build.log`. Do not repeatedly reload blindly.

### Corrective action
Regenerate current package, whose launcher triggers reboot over SSH rather than `vagrant reload`. If initial provisioning cannot mount `/vagrant`, use a base box with compatible Guest Additions.

### Resume or rebuild?
If all stages passed and VM is healthy, resume may finish reboot/package/publication. Unknown identity/shared-folder state: rebuild.

### Verification
SSH returns after reboot; SQL service is enabled/active, port listens, and local authentication succeeds.

## Stale global status, orphaned VM, box collision, or existing output

### Meaning
Vagrant/VirtualBox/output resources from earlier runs conflict or no longer map cleanly.

### Likely causes
Manual folder deletion, duplicate `vm.name`, interrupted cleanup, duplicate box name/version, or generator output without `-Force`.

### Diagnostics
```powershell
vagrant global-status
vagrant global-status --prune
vagrant box list
VBoxManage list vms
Get-ChildItem .\output
```

### Corrective action
Use project cleanup while build metadata exists. Prune stale status. Confirm ownership before destructively removing orphaned VirtualBox VMs. Choose a unique local box name or remove obsolete version. Use generator `-Force` only when replacing derived output intentionally.

### Resume or rebuild?
Resolve catalog/output conflicts and retry. Orphaned/unknown build VM should be destroyed and rebuilt.

### Verification
Global status, VirtualBox VM list, box list, and output directory show only intended resources.

## Checksum validation fails

### Meaning
The ZIP or `.box` bytes do not match the provided SHA-256 evidence.

### Likely causes
Incomplete copy/download, modified artifact, mismatched checksum file, or corruption.

### Diagnostics
```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath '<artifact>'
Get-Content '<artifact>.sha256'
```

### Corrective action
Do not use the artifact. Recopy from trusted source or regenerate/republish it. Note that the generated-package ZIP checksum line contains hash plus filename, while the published box checksum currently contains the lowercase hash only.

### Resume or rebuild?
Repackage/republish if source VM is trusted; otherwise clean rebuild.

### Verification
Calculated lowercase hash exactly matches recorded hash.
