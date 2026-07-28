# 08 — Command reference

This appendix is a concise index. Read the linked procedures before destructive commands.

## Repository validation

**Working directory:** source repository root.

```powershell
pwsh .\Invoke-Tests.ps1
Get-Content .\profiles\windchill-13.1.2-sqlserver.json -Raw | ConvertFrom-Json -Depth 100 | Out-Null
```

The test launcher runs Pester when installed; otherwise it runs a generation smoke check.

## Package generation

**Working directory:** source repository root.

```powershell
pwsh .\Generate-Package.ps1 -ProfilePath .\profiles\windchill-13.1.2-sqlserver.json -OutputDirectory .\output -Force
```

`ProfilePath` and `OutputDirectory` are mandatory; `Force` replaces same-name outputs.

## Extracted-package preparation and build

**Working directory:** extracted package root.

```powershell
Copy-Item .\secrets.example.json .\secrets.json
pwsh .\Test-Prerequisites.ps1 -ConfigPath .\config.json
pwsh .\Start-Foundation-Build.ps1
```

Edit/protect `secrets.json` before start. Start has no parameters and creates a timestamped build directory.

## Build monitoring

**Host log; working directory:** any with absolute path.

```powershell
Get-Content '<build-dir>\build.log' -Tail 100 -Wait
```

**Vagrant/guest; working directory:** build directory.

```powershell
vagrant status
vagrant ssh
vagrant ssh-config
```

Guest read-only diagnostics:

```bash
sudo ls -lh /var/lib/windchill-foundation/logs
sudo systemctl status mssql-server --no-pager
sudo journalctl -u mssql-server -n 200 --no-pager
sudo ss -ltnp
free -h
df -h
```

## Resume and cleanup

**Working directory:** extracted package, using the printed absolute build path.

```powershell
pwsh .\Resume-Foundation-Build.ps1 -BuildDirectory '<build-dir>'
pwsh .\Clean-Foundation-Build.ps1 -BuildDirectory '<build-dir>'
pwsh .\Clean-Foundation-Build.ps1 -BuildDirectory '<build-dir>' -Force
```

Resume reprovisions incomplete stages, reboot-validates, packages, and publishes. Cleanup destroys the VM before deleting the directory; `Force` skips the `YES` prompt.

## Vagrant lifecycle

**Working directory:** environment directory containing `Vagrantfile` unless marked “any.”

```powershell
vagrant version                  # any directory
vagrant global-status            # any directory
vagrant global-status --prune    # any directory
vagrant status
vagrant up --provider=virtualbox
vagrant halt
vagrant suspend
vagrant resume
vagrant reload
vagrant reload --provision
vagrant provision
vagrant ssh
vagrant ssh-config
vagrant destroy
vagrant destroy -f
```

`halt`/`suspend` preserve VM; `destroy` deletes it. See chapter 03 for details.

## Box management

**Working directory:** any, except relative box path resolves from current directory.

```powershell
vagrant box list
vagrant box add '<local-box-name>' '<path-to-box>'
vagrant box remove '<local-box-name>'
```

Boxes and VMs are separate resources.

## VirtualBox inspection

**Working directory:** any.

```powershell
VBoxManage --version
VBoxManage list runningvms
VBoxManage list vms
```

Use Vagrant—not VirtualBox GUI—as primary lifecycle controller.

## Artifact validation

**Working directory:** artifact directory.

```powershell
Get-ChildItem
Get-FileHash -Algorithm SHA256 -LiteralPath '<artifact>'
Get-Content '<artifact>.sha256'
Get-Content .\foundation-manifest.json -Raw | ConvertFrom-Json
Get-Content .\validation-report.json -Raw | ConvertFrom-Json
Get-Content .\validation-report.txt
```

Do not use an artifact whose calculated hash differs.

## Test a generated box

**Working directory:** publication directory for `box add`, then empty test directory for environment commands.

```powershell
vagrant box add '<local-name>' '.\<generated-box>.box'
New-Item -ItemType Directory -Force '<test-dir>' | Out-Null
Set-Location '<test-dir>'
vagrant init '<local-name>'
vagrant up --provider=virtualbox
vagrant ssh
vagrant halt
vagrant destroy -f
```

Follow chapter 07 for SQL/Java/reboot validation and cleanup.
