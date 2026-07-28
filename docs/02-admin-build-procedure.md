# 02 — Admin build procedure

## Purpose and when to use this runbook

Use this procedure to generate a provider-specific Admin package from the source repository and run it on a Windows host through successful box publication. It assumes no prior Vagrant knowledge; read [03 — Vagrant, box, and VirtualBox operations](03-box-usage-and-ssh.md) before manually manipulating a VM.

All examples use the active Windchill 13.1.2 profile. Substitute `profiles\windchill-12.1.2-sqlserver.json` only when intentionally testing that non-certified example.

## 1. Obtain the source repository

**Working directory:** a parent directory in which you want the source repository.

Git is optional for generated-package runtime. If Git is available for source development:

```powershell
git clone https://github.com/joshpetrick/wcAdminInstallerPOC.git
cd .\wcAdminInstallerPOC
```

Alternatively, download and extract a repository archive, then open PowerShell 7 in the extracted root. Confirm the root by checking required files:

```powershell
Get-Location
Test-Path .\Generate-Package.ps1
Test-Path .\profiles\windchill-13.1.2-sqlserver.json
Test-Path .\package-template\Vagrantfile.template
```

All three `Test-Path` commands should return `True`.

## 2. Install and verify host prerequisites

### 2.1 Software and host capacity

| Requirement | Project use | Verification | Notes |
| --- | --- | --- | --- |
| 64-bit Windows host | Runs PowerShell launchers, Vagrant, and VirtualBox | `Get-CimInstance Win32_OperatingSystem | Select-Object Caption,OSArchitecture` | The runtime scripts use Windows paths and PowerShell 7. |
| PowerShell 7+ | Generator and launchers | `$PSVersionTable.PSVersion`; `pwsh --version` | Windows PowerShell 5.1 is insufficient because scripts declare `#requires -Version 7.0`. |
| Vagrant CLI | Downloads base box, creates/provisions/packages VM | `vagrant version` | Presence is checked; this repository does not enforce a specific version. Use a version compatible with installed VirtualBox. |
| Oracle VirtualBox | Hypervisor and `VBoxManage` | `VBoxManage --version` | Vagrant does not include VirtualBox. The prerequisite script also checks common install paths. |
| Hardware virtualization | Runs 64-bit guest | `Get-CimInstance Win32_Processor | Select-Object VirtualizationFirmwareEnabled` | Enable Intel VT-x/AMD-V in firmware when `False`. Windows policy/hypervisors can still affect availability. |
| RAM | Active profiles request 12,288 MB guest RAM | `Get-CimInstance Win32_ComputerSystem | Select-Object TotalPhysicalMemory` | Leave enough memory for Windows and other applications. The prerequisite script does not measure RAM. |
| Disk | Profile declares a 250 GB virtual primary disk | `Get-PSDrive -PSProvider FileSystem` | Virtual disks are commonly sparse, but peak use and box creation require substantial free space. The script does not measure disk. |
| Network | Base box, AlmaLinux updates, Corretto, Microsoft packages | See endpoint checks below | Guest uses NAT; no bridged network or public SQL port is configured. |

The project commonly uses VirtualBox 7.x, but compatibility is determined by the installed Vagrant/VirtualBox pair. Verify Vagrant sees the provider by running `vagrant version`, then use the generated package's `Test-Prerequisites.ps1`. If Hyper-V, Windows Hypervisor Platform, WSL2, Device Guard, or another hypervisor owns hardware virtualization and VirtualBox cannot start a VM, follow organizational guidance before changing Windows features.

### 2.2 Verify executables in PowerShell 7

**Working directory:** any directory.

```powershell
$PSVersionTable.PSVersion
vagrant version
VBoxManage --version
```

If only the full VirtualBox path works, restart PowerShell after installation or add its install directory to `PATH`:

```powershell
& 'C:\Program Files\Oracle\VirtualBox\VBoxManage.exe' --version
```

### 2.3 Verify network/proxy readiness

**Working directory:** any directory on the host.

```powershell
Resolve-DnsName packages.microsoft.com
Test-NetConnection packages.microsoft.com -Port 443
Resolve-DnsName yum.corretto.aws
Test-NetConnection yum.corretto.aws -Port 443
```

These host tests do not prove guest access, but they identify obvious DNS/HTTPS blocks. The guest also needs the selected AlmaLinux repositories and Vagrant box registry access. Corporate proxies or TLS inspection may require Vagrant/guest proxy and trusted-CA configuration; the current scripts do not define proxy profile fields. Resolve that infrastructure requirement before the build.

## 3. Review and test the source repository

**Working directory:** source repository root.

```powershell
pwsh .\Invoke-Tests.ps1
```

`Invoke-Tests.ps1` has no parameters. If Pester is installed, it runs `tests\` with `-CI`; otherwise it warns and generates the active 13.1.2 package in `$env:TMP\wc poc output` as a smoke check. A smoke check is not a VM integration build.

Before choosing a profile, inspect the available files:

```powershell
Get-ChildItem .\profiles\*.json
Get-Content .\profiles\windchill-13.1.2-sqlserver.json
```

See [04 — Profiles and new Windchill versions](04-profiles-and-new-windchill-versions.md) before changing values.

## 4. Generate the Admin package

### Purpose

The generator validates key profile/provider rules, copies runtime templates, excludes Oracle implementation files from SQL Server output, writes profile-derived `config.json`, and creates a directory, ZIP, ZIP checksum, and generation report.

### Syntax and parameters

```powershell
pwsh .\Generate-Package.ps1 `
  -ProfilePath <profile-json> `
  -OutputDirectory <output-directory> `
  [-Force]
```

| Parameter | Required | Behavior |
| --- | --- | --- |
| `-ProfilePath` | Yes | Absolute path, path relative to current directory when it exists, or fallback path relative to repository root. |
| `-OutputDirectory` | Yes | Absolute path, or relative path resolved below the source repository root. |
| `-Force` | No | Removes existing package directory, ZIP, checksum, and generation report with the same derived name before regenerating. Without it, existing output causes a failure. |

### Commands

**Working directory:** source repository root.

Relative-path example:

```powershell
pwsh .\Generate-Package.ps1 -ProfilePath .\profiles\windchill-13.1.2-sqlserver.json -OutputDirectory .\output -Force
```

Absolute-path example:

```powershell
pwsh .\Generate-Package.ps1 `
  -ProfilePath 'C:\src\wcAdminInstallerPOC\profiles\windchill-13.1.2-sqlserver.json' `
  -OutputDirectory 'C:\AdminPackages' `
  -Force
```

For the active profile, expect:

```text
output\
├── wc-13.1.2-foundation-build-sqlserver-0.1.0\
├── wc-13.1.2-foundation-build-sqlserver-0.1.0.zip
├── wc-13.1.2-foundation-build-sqlserver-0.1.0.zip.sha256
└── wc-13.1.2-foundation-build-sqlserver-0.1.0-generation-report.json
```

Validate generation without revealing secrets:

```powershell
Get-ChildItem .\output\wc-13.1.2-foundation-build-sqlserver-0.1.0*
Get-Content .\output\wc-13.1.2-foundation-build-sqlserver-0.1.0-generation-report.json | ConvertFrom-Json
Get-Content .\output\wc-13.1.2-foundation-build-sqlserver-0.1.0.zip.sha256
```

The report should show `databaseProvider` as `SQLSERVER` and `secretsIncluded` as `false`.

## 5. Extract and inspect the generated package

**Working directory:** directory containing the ZIP.

```powershell
$zip = '.\wc-13.1.2-foundation-build-sqlserver-0.1.0.zip'
$destination = '.\wc-13.1.2-foundation-build-sqlserver-0.1.0-extracted'
Expand-Archive -LiteralPath $zip -DestinationPath $destination
Set-Location $destination
Get-ChildItem
```

Verify at least:

```powershell
Test-Path .\Start-Foundation-Build.ps1
Test-Path .\Resume-Foundation-Build.ps1
Test-Path .\Clean-Foundation-Build.ps1
Test-Path .\Vagrantfile
Test-Path .\config.json
Test-Path .\secrets.example.json
Test-Path .\scripts\database-providers\sqlserver\install.sh
Test-Path .\scripts\database-providers\oracle
```

The first seven checks should be `True`; the Oracle provider check should be `False` for a generated SQL Server package.

## 6. Create and protect the secrets file

**Working directory:** extracted package directory.

```powershell
Copy-Item .\secrets.example.json .\secrets.json
notepad .\secrets.json
```

Set `database.sqlServer.saPassword` without changing the JSON structure. It must be nonempty, not `CHANGE_ME`/`Password123`, at least 12 characters, and contain uppercase, lowercase, numeric, and symbol characters. Do not put the value in command history, screenshots, tickets, or documentation.

The first start command also creates `secrets.json` automatically from the example and exits with instructions if the file is absent. Pre-creating it makes the workflow explicit.

Restrict access according to local policy. One Windows example is:

```powershell
icacls .\secrets.json /inheritance:r /grant:r "$env:USERNAME:(R,W)"
```

Review [06 — Security and credentials](06-security-and-credentials.md) before proceeding. Both this extracted package and the copied build directory retain the file.

## 7. Run package prerequisite validation

**Working directory:** extracted package directory.

```powershell
pwsh .\Test-Prerequisites.ps1 -ConfigPath .\config.json
```

`-ConfigPath` is mandatory. The script verifies PowerShell 7, active `SQLSERVER` provider, Vagrant executable, and `VBoxManage` executable. It does **not** verify version compatibility, hardware virtualization, memory, disk, or repository access; those are manual checks from section 2.

Expected final message: `Prerequisite checks passed for SQLSERVER provider.`

## 8. Start the foundation build

### Syntax

`Start-Foundation-Build.ps1` has no parameters and must be run from the extracted package because it locates `Vagrantfile`, `config.json`, and `secrets.json` using its script directory.

**Working directory:** extracted package directory.

```powershell
pwsh .\Start-Foundation-Build.ps1
```

The launcher:

1. validates required files and password shape;
2. runs prerequisite checks;
3. creates `<paths.buildDirectory>\<vm.name>-<yyyyMMddHHmmss>`;
4. copies package content, including `secrets.json`, into that build directory;
5. runs `vagrant up --provider=virtualbox` and records `build.log`;
6. triggers/validates a reboot over SSH;
7. halts and packages the VM;
8. publishes artifacts under the mock repository path.

For the active profile, the build directory resembles:

```text
C:\WindchillFoundationPOC\Builds\wc131-foundation-sqlserver-build-20260728123000
```

The terminal remains attached while Vagrant runs. Do not close it merely because package installation is quiet. Opening a second PowerShell 7 window for read-only monitoring is safe.

## 9. Monitor progress

**Working directory for host log commands:** any directory when using the absolute build path.

```powershell
Get-Content -Path '<build-dir>\build.log' -Tail 100 -Wait
```

Press `Ctrl+C` only in the monitoring window to stop following the log; this does not stop the build in the original window.

**Working directory for Vagrant commands:** build directory.

```powershell
Set-Location '<build-dir>'
vagrant status
vagrant ssh
```

Inside the guest, use read-only diagnostics:

```bash
sudo ls -lh /var/lib/windchill-foundation/logs
sudo tail -n 100 /var/lib/windchill-foundation/logs/04-configure-database.log
sudo systemctl status mssql-server --no-pager
sudo journalctl -u mssql-server -n 100 --no-pager
sudo ss -ltnp
free -h
df -h
java -version
exit
```

`exit` closes SSH; it does not stop the VM. Stage 01 updates the OS, stage 02 downloads Java, and stage 03 downloads SQL Server, so these can be slow. Healthy activity includes changing log timestamps, package-manager processes, CPU/disk/network activity, or new journal entries. See [05 — Monitoring and troubleshooting](05-troubleshooting.md) before assuming a build is hung.

## 10. Recognize successful completion

The original terminal should print:

```text
Build completed and published to <mock-repository-path>
```

The active profile publishes under:

```text
C:\WindchillFoundationPOC\MockYDrive\Foundations\wc-13.1.2\0.1.0\virtualbox\sqlserver
```

Expected published files are the profile-derived `.box`, `.box.sha256`, `foundation-manifest.json`, `validation-report.json`, `validation-report.txt`, and `build.log`. Inspect and manually validate a second VM using [07 — Artifacts and success validation](07-artifacts-and-success-validation.md). The current launcher does not automatically create that second environment.

## 11. Recover from a failure

A start failure prints exact commands for the timestamped build directory.

### Inspect

```powershell
Get-Content -Path '<build-dir>\build.log' -Tail 200
```

### Resume a known recoverable build

**Working directory:** extracted package directory (or any directory if using the absolute script path).

```powershell
pwsh .\Resume-Foundation-Build.ps1 -BuildDirectory '<build-dir>'
```

`-BuildDirectory` is optional and defaults to the current directory. The launcher runs `vagrant provision`; completed stage markers are skipped. After provisioning it performs reboot validation, halts, packages, and publishes the build. Resume only when the VM and credential/configuration state are trustworthy—for example, a transient repository outage before partial database setup.

### Discard and rebuild

**Working directory:** extracted package directory (or any directory if using the absolute script path).

```powershell
pwsh .\Clean-Foundation-Build.ps1 -BuildDirectory '<build-dir>'
```

`-BuildDirectory` defaults to the current directory. Without `-Force`, cleanup requires typing exactly `YES`. With `-Force`, it does not prompt. If a `Vagrantfile` exists, it runs `vagrant destroy -f` before deleting the directory. If no Vagrantfile exists, it warns and removes only the directory.

Use a clean rebuild when SQL Server setup partially completed with a bad password/configuration, VM state is unknown, the base profile/package changed materially, or validation indicates corruption.

> **Never delete an active build directory first.** Doing so loses Vagrant metadata while leaving an orphaned VirtualBox VM. Use `Clean-Foundation-Build.ps1` or `vagrant destroy -f` from the build directory first.

## 12. Post-build cleanup

After published artifacts and a separate test environment are validated:

1. Destroy/remove any manual test environment as described in chapter 07.
2. Clean the original build VM/directory with `Clean-Foundation-Build.ps1` if it is no longer needed.
3. Delete `secrets.json` from the extracted package when no longer required.
4. Remove obsolete registered boxes separately with `vagrant box remove`; destroying a VM does not remove its box catalog entry.

Retain published evidence according to team policy. Never retain the extracted package/build directory merely as an artifact archive because each contains the secrets file.
