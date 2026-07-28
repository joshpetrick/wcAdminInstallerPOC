# 07 — Artifacts and success validation

## What success looks like

A successful launcher run prints `Build completed and published to ...`, leaves the build VM halted, and writes all required publication artifacts. Successful provisioning alone is not final success; packaging/publication must also finish.

For the active profile:

```text
C:\WindchillFoundationPOC\MockYDrive\Foundations\wc-13.1.2\0.1.0\virtualbox\sqlserver\
├── wc-13.1.2-foundation-alma9-sqlserver2022-virtualbox-0.1.0.box
├── wc-13.1.2-foundation-alma9-sqlserver2022-virtualbox-0.1.0.box.sha256
├── foundation-manifest.json
├── validation-report.json
├── validation-report.txt
└── build.log
```

The 12.1.2 example substitutes `wc-12.1.2`, `alma8`, and `sqlserver2019`.

## Artifact reference

| Artifact/location | Producer and consumer | Contents/sensitivity | Retention and validation |
| --- | --- | --- | --- |
| Generated package directory | Generator output root | Runnable package, empty example secret, profile config; no populated secret | Useful for inspection; can regenerate. Confirm SQL provider present/Oracle absent. |
| Generated package ZIP | Generator output root | Portable copy of generated package | Retain/distribute with ZIP checksum. |
| `<zip>.sha256` | Generator output root | Lowercase hash plus ZIP filename | Compare before extraction. |
| `*-generation-report.json` | Generator output root | Package paths/hash/provider and `secretsIncluded:false` | Retain with generation evidence; source paths may reveal local directory names. |
| Timestamped build directory | `paths.buildDirectory` | Vagrant metadata, host log, reports, box, and **plaintext copied `secrets.json`** | Restrict access; clean after publication/validation. Do not use as a shareable artifact. |
| Generated foundation `.box` | Build directory then mock repository | VirtualBox template containing configured SQL Server/system DBs and retained SA credential | Sensitive reusable artifact; verify checksum and access policy. |
| `.box.sha256` | Mock repository | Lowercase hash only (current implementation) | Compare with `Get-FileHash`. |
| `foundation-manifest.json` | Guest validation, copied to build/publish | Resolved OS and SQL package/product/version/edition; `POC_NOT_CERTIFIED` | Retain with box. It does not currently record Java metadata. |
| `validation-report.json` | Guest validation | Overall PASS, resolved SQL metadata, and four named checks | Retain with box; it summarizes but does not replace stage logs. |
| `validation-report.txt` | Guest validation | Human-readable PASS lines | Quick operator evidence. |
| `build.log` | Host launcher/Vagrant | Vagrant/provision output; should not intentionally include password | Retain for diagnostics after reviewing for environment-sensitive data. |
| Guest `/var/lib/windchill-foundation/logs` | `stage_run` | Per-stage detailed logs | Remain in VM/box unless otherwise removed; inspect for diagnosis. |
| Guest stage markers | `stage_run` | JSON timing/status for completed stages | Drive resume skip behavior. |
| Guest sanitization report | Provider sanitizer | Lists selected removed/preserved categories | Remains under guest state; current launcher does not publish it separately. |

`paths.outputDirectory`, `defaultHostRoot`, `mediaDirectory`, and `cacheDirectory` are not active output destinations in the current scripts. Package generation uses `-OutputDirectory`; build publication uses `paths.mockRepositoryDirectory`.

## Verify generator artifacts

**Working directory:** source repository root (for relative examples).

```powershell
Get-ChildItem .\output\wc-13.1.2-foundation-build-sqlserver-0.1.0*
$zip = '.\output\wc-13.1.2-foundation-build-sqlserver-0.1.0.zip'
(Get-FileHash -Algorithm SHA256 -LiteralPath $zip).Hash.ToLowerInvariant()
Get-Content "$zip.sha256"
Get-Content .\output\wc-13.1.2-foundation-build-sqlserver-0.1.0-generation-report.json -Raw | ConvertFrom-Json
```

The computed hash must equal the first value in the checksum line.

## Verify published artifacts

**Working directory:** mock publication directory.

```powershell
Get-ChildItem
$box = '.\wc-13.1.2-foundation-alma9-sqlserver2022-virtualbox-0.1.0.box'
$actual = (Get-FileHash -Algorithm SHA256 -LiteralPath $box).Hash.ToLowerInvariant()
$expected = (Get-Content "$box.sha256" -Raw).Trim().ToLowerInvariant()
$actual -eq $expected
Get-Content .\foundation-manifest.json -Raw | ConvertFrom-Json
Get-Content .\validation-report.json -Raw | ConvertFrom-Json
Get-Content .\validation-report.txt
```

Expected comparison is `True`; manifest database `validationStatus` is `PASSED`; report `status` is `PASS`; compatibility remains `POC_NOT_CERTIFIED`. Confirm the resolved version meets the selected profile and edition contains `Developer`.

## Manual second-VM validation

The current launcher packages and publishes the box but does **not** automatically boot a second VM. Perform this manual integration validation before treating the artifact as reusable evidence.

### 1. Register the box

**Working directory:** publication directory.

```powershell
vagrant box add wc-13.1.2-foundation-sqlserver .\wc-13.1.2-foundation-alma9-sqlserver2022-virtualbox-0.1.0.box
vagrant box list
```

### 2. Create and boot an isolated test environment

**Working directory:** a parent intended for temporary test environments.

```powershell
New-Item -ItemType Directory -Force C:\WindchillFoundationPOC\BoxTests\wc131-validation | Out-Null
Set-Location C:\WindchillFoundationPOC\BoxTests\wc131-validation
vagrant init wc-13.1.2-foundation-sqlserver
vagrant up --provider=virtualbox
vagrant status
vagrant ssh
```

Expected Vagrant state is `running` and SSH succeeds.

### 3. Validate inside the guest

These checks are read-only until the explicitly temporary database test. At the guest prompt:

```bash
cat /etc/os-release
java -version
javac -version
sudo systemctl is-enabled mssql-server
sudo systemctl is-active mssql-server
sudo ss -ltnp | grep ':1433 '
/opt/mssql-tools18/bin/sqlcmd -?
sudo /opt/mssql/bin/mssql-conf get sqlagent.enabled
free -h
df -h /var/opt/mssql
```

Expected active-profile results include AlmaLinux major 9/minor ≥6, Java 21, enabled/active SQL Server, and local listener 1433. For the 12.1.2 profile, expect AlmaLinux 8.6+ and Java 11.

To validate authenticated SQL metadata without putting the password in shell history:

```bash
read -s -p 'SA password: ' SQLCMDPASSWORD; echo
export SQLCMDPASSWORD
/opt/mssql-tools18/bin/sqlcmd -S localhost,1433 -U sa -C -l 30 -Q "SELECT SERVERPROPERTY('ProductVersion'), SERVERPROPERTY('ProductLevel'), SERVERPROPERTY('Edition'), SERVERPROPERTY('EngineEdition'); SELECT value_in_use FROM sys.configurations WHERE name IN ('contained database authentication','max server memory (MB)','Agent XPs');"
unset SQLCMDPASSWORD
```

Use the authorized POC secret retained by the instance. Do not paste it into the command. Confirm product/version/edition and configuration match the profile.

### 4. Functional temporary database validation

```bash
read -s -p 'SA password: ' SQLCMDPASSWORD; echo
export SQLCMDPASSWORD
/opt/mssql-tools18/bin/sqlcmd -S localhost,1433 -U sa -C -l 30 -Q "CREATE DATABASE FoundationBoxValidation;"
/opt/mssql-tools18/bin/sqlcmd -S localhost,1433 -U sa -C -l 30 -d FoundationBoxValidation -Q "CREATE TABLE dbo.Probe(Id int NOT NULL PRIMARY KEY, Value nvarchar(50) NOT NULL); INSERT dbo.Probe VALUES (1,N'PASS'); SELECT * FROM dbo.Probe;"
/opt/mssql-tools18/bin/sqlcmd -S localhost,1433 -U sa -C -l 30 -Q "ALTER DATABASE FoundationBoxValidation SET SINGLE_USER WITH ROLLBACK IMMEDIATE; DROP DATABASE FoundationBoxValidation;"
unset SQLCMDPASSWORD
exit
```

Expected query returns row `1 / PASS`; final drop succeeds. This is not a Windchill database.

### 5. Validate reboot persistence

**Working directory:** test environment on Windows.

```powershell
vagrant reload
vagrant ssh -c 'sudo systemctl is-enabled mssql-server && sudo systemctl is-active mssql-server && sudo ss -ltn | grep -q ":1433 "'
```

If `vagrant reload` fails on shared folders because of Guest Additions, investigate before approving the box; do not hide the failure. The build launcher uses a different SSH-managed reboot path specifically after sanitization.

### 6. Destroy test resources

```powershell
vagrant destroy -f
Set-Location ..
Remove-Item -Recurse -Force .\wc131-validation
vagrant box remove wc-13.1.2-foundation-sqlserver
```

Omit `box remove` when retaining the registered box for authorized local use. Destroying the VM alone does not remove it.

## Success checklist

- [ ] Generator ZIP hash matches.
- [ ] Generated package has SQL provider only and no populated secrets.
- [ ] Build terminal reports publication completion.
- [ ] Build VM is halted after package creation.
- [ ] Published box hash matches.
- [ ] Manifest identifies exact OS/SQL versions and `POC_NOT_CERTIFIED`.
- [ ] Validation JSON/text report PASS.
- [ ] Separate test environment boots and SSH works.
- [ ] Java and SQL Server match profile.
- [ ] Service/listener/auth/configuration survive reboot.
- [ ] Temporary test database is removed.
- [ ] Test environment is destroyed.
- [ ] Build directory and extracted-package secrets are cleaned when no longer needed.
