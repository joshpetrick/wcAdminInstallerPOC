# 03 — Vagrant, box, and VirtualBox operations

## Purpose and mental model

Use this chapter when operating a build VM or testing a generated foundation box. Vagrant should remain the primary lifecycle controller; VirtualBox is the underlying provider.

- A **base box** is a reusable template referenced by a profile, such as `almalinux/9`.
- `vagrant box add` installs a box into Vagrant's local box catalog.
- A **Vagrant environment** is a directory containing a `Vagrantfile` and its hidden `.vagrant` metadata.
- `vagrant up` creates a VM from a box or starts the existing VM for that environment.
- The VM and registered box are different resources. Destroying a VM does not remove the box. Removing a box does not automatically delete an existing VM.
- Most Vagrant environment commands operate on the `Vagrantfile` in the **current directory**. Always confirm `Get-Location` and `Test-Path .\Vagrantfile` first.

## Vagrant command behavior

| Command | Required working directory | Preserves guest disk? | Reruns provisioning? | Deletes VM? | Affects box catalog? | Typical use/caution |
| --- | --- | --- | --- | --- | --- | --- |
| `vagrant version` | Any | N/A | No | No | No | Show installed/latest-known Vagrant information. Network availability can affect latest-version reporting. |
| `vagrant global-status` | Any | Yes | No | No | No | List known environments. Entries may be stale. |
| `vagrant global-status --prune` | Any | Yes | No | No | No | Remove stale status records; does not intentionally destroy live VMs. |
| `vagrant status` | Environment | Yes | No | No | No | Show current environment state. |
| `vagrant up` | Environment | Yes | First creation normally provisions; starting an existing provisioned VM normally does not | No | May download/add required base box | Create/start using configured providers. This project prefers explicit VirtualBox. |
| `vagrant up --provider=virtualbox` | Environment | Yes | Same as `up` | No | May download/add base box | Project start command; avoids provider ambiguity. |
| `vagrant halt` | Environment | Yes | No | No | No | Graceful guest shutdown where possible. Preferred over hard power-off. |
| `vagrant suspend` | Environment | Yes, including memory state | No | No | No | Save VM state; consumes host storage and is less portable across host changes. |
| `vagrant resume` | Environment | Yes | No | No | No | Resume a suspended (`saved`) VM. This is a Vagrant command, distinct from the project's `Resume-Foundation-Build.ps1`. |
| `vagrant reload` | Environment | Yes | No unless requested | No | No | Restart VM and apply Vagrantfile-level settings. Shared folders are remounted. |
| `vagrant reload --provision` | Environment | Yes | Yes | No | No | Restart then run provisioners. Project stage markers may skip completed stages. |
| `vagrant provision` | Environment | Yes | Yes | No | No | Run provisioners without recreating VM. Project resume uses this. |
| `vagrant ssh` | Running environment | Yes | No | No | No | Open guest shell; `exit` returns to PowerShell without stopping VM. |
| `vagrant ssh-config` | Environment | Yes | No | No | No | Print host, forwarded SSH port, user, and key for another SSH client. Treat key path as sensitive. |
| `vagrant destroy` | Environment | No | No | Yes, after confirmation | No | Permanently delete VM/disk, not the environment directory or registered box. |
| `vagrant destroy -f` | Environment | No | No | Yes, no prompt | No | Used by project cleanup; verify directory before running. |
| `vagrant box list` | Any | N/A | No | No | Reads catalog | List registered reusable boxes/versions/providers. |
| `vagrant box add <name> <path>` | Any | N/A | No | No | Adds box | Register a generated `.box` under a chosen local name. |
| `vagrant box remove <name>` | Any | Existing VMs generally remain | No | No | Removes box/version | Remove obsolete catalog data; specify version/provider if Vagrant reports ambiguity. |

## Interpret `vagrant status`

| State | Meaning | Normal next action |
| --- | --- | --- |
| `not created` | No VM exists for this environment. | `vagrant up --provider=virtualbox`. |
| `running` | VM is powered on. | `vagrant ssh`, `vagrant halt`, or continue provisioning. |
| `poweroff` | VM exists but is shut down. | `vagrant up`. Disk state is preserved. |
| `saved` | VM was suspended with memory state. | `vagrant resume`. |
| `aborted` | VirtualBox reports an unclean stop/crash. | Inspect logs/state; try `vagrant up` only if disk state is trustworthy, otherwise destroy/rebuild. |

## Common lifecycle examples

### Start work

**Working directory:** a directory containing the intended `Vagrantfile`.

```powershell
cd '<vagrant-environment-directory>'
Test-Path .\Vagrantfile
vagrant status
vagrant up --provider=virtualbox
vagrant ssh
```

### Stop while preserving disk state

```powershell
vagrant halt
```

Closing the VirtualBox Manager GUI does not necessarily stop a headless/running VM. Confirm with `vagrant status`.

### Suspend and resume

```powershell
vagrant suspend
vagrant resume
```

Use suspend for a short pause on the same host. Prefer `halt` before host upgrades or long retention.

### Restart after Vagrantfile changes

```powershell
vagrant reload
```

This preserves disks, reboots, reapplies Vagrant configuration, and does not provision unless `--provision` is supplied.

### Rerun provisioning

```powershell
vagrant provision
```

or restart first:

```powershell
vagrant reload --provision
```

For project build VMs, prefer `Resume-Foundation-Build.ps1`; it understands the project completion path in addition to stage provisioning.

### Inspect all known environments

**Working directory:** any directory.

```powershell
vagrant global-status
vagrant global-status --prune
```

A global-status ID can sometimes be used with Vagrant commands, but the safest project workflow is to change to the exact build directory.

### Destroy an unwanted environment

```powershell
cd '<vagrant-environment-directory>'
vagrant destroy -f
```

For project build directories, prefer:

```powershell
pwsh '<extracted-package>\Clean-Foundation-Build.ps1' -BuildDirectory '<build-dir>'
```

The project script destroys the VM before deleting the directory. Manually deleting a build folder first can orphan the VM.

## Register and test a generated foundation box

A generated `.box` is a reusable template, not a running VM. The current build launcher publishes, but does not automatically boot, a separate validation environment.

### 1. Register it

**Working directory:** published artifact directory, or use an absolute box path.

```powershell
vagrant box add wc-13.1.2-foundation-sqlserver .\wc-13.1.2-foundation-alma9-sqlserver2022-virtualbox-0.1.0.box
vagrant box list
```

The chosen catalog name is local metadata; it need not equal the filename.

### 2. Create a test environment

**Working directory:** an empty temporary parent directory.

```powershell
New-Item -ItemType Directory -Path C:\WindchillFoundationPOC\BoxTests\wc131-test
Set-Location C:\WindchillFoundationPOC\BoxTests\wc131-test
vagrant init wc-13.1.2-foundation-sqlserver
vagrant up --provider=virtualbox
vagrant status
vagrant ssh
```

`vagrant init` creates a minimal `Vagrantfile`. NAT and Vagrant's SSH forwarding are sufficient; do not add bridged networking or a public SQL Server forward for this POC.

### 3. SSH and exit safely

Vagrant normally uses its `vagrant` account and environment-specific private key:

```powershell
vagrant ssh
```

Inside the guest:

```bash
cat /etc/os-release
java -version
sudo systemctl status mssql-server --no-pager
sudo ss -ltnp | grep 1433
exit
```

`exit` closes only the SSH session. For PuTTY or another client, obtain connection details:

```powershell
vagrant ssh-config
```

Use the reported `HostName`, `Port`, `User`, and `IdentityFile`; key conversion requirements depend on the SSH client.

### 4. Stop and remove test resources

```powershell
vagrant halt
vagrant destroy -f
Set-Location ..
Remove-Item -Recurse -Force .\wc131-test
```

Destroying the test VM does not remove the registered box. Remove it separately when obsolete:

```powershell
vagrant box remove 'wc-13.1.2-foundation-sqlserver'
```

## VirtualBox operations and diagnostics

### Keep Vagrant in control

Avoid casually renaming, moving, deleting, snapshotting, or changing Vagrant-managed VMs in VirtualBox Manager. Those changes can desynchronize `.vagrant` metadata. Use VirtualBox primarily to observe state and logs.

**Working directory for these commands:** any directory.

```powershell
VBoxManage list runningvms
VBoxManage list vms
```

The profile's `vm.name` becomes the VirtualBox VM name (for example, `wc131-foundation-sqlserver-build`), though concurrent builds using the same name may collide.

VirtualBox VM logs are commonly available through VirtualBox Manager (**VM → Show Log**) and under that VM's machine folder (for example, `Logs\VBox.log`). Use the GUI to locate the configured machine folder rather than assuming a path.

### GUI close and hard power-off

Closing VirtualBox Manager normally closes only the manager window; a headless VM can continue running. If VirtualBox prompts about a running console VM, choose a graceful guest shutdown or save state deliberately. A hard power-off is appropriate only when the guest is unresponsive and normal `vagrant halt`/guest shutdown cannot work; it can produce an `aborted` state or filesystem/database recovery on next boot.

### Common conflicts

- **Hardware virtualization unavailable:** verify firmware VT-x/AMD-V and competing Windows hypervisor/security settings.
- **Host-only adapter errors:** this POC uses NAT only, so unexpected host-only configuration may come from a modified Vagrantfile or stale VirtualBox networking. Inspect before deleting adapters used by other VMs.
- **Shared-folder/vboxsf errors:** the base box may lack compatible Guest Additions. Project reboot validation intentionally avoids `vagrant reload` after sanitization to reduce remount dependency, but provisioning initially requires `/vagrant`.
- **Orphaned VM:** if a build folder was deleted prematurely, identify the VM with `VBoxManage list vms`; confirm it belongs to this project before removing it through VirtualBox or `VBoxManage unregistervm <uuid> --delete`. This is destructive and should be a last-resort cleanup.

See [05 — Monitoring and troubleshooting](05-troubleshooting.md) before destructive remediation.
