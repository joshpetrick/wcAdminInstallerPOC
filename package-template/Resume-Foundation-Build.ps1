#requires -Version 7.0
param(
  [string]$BuildDirectory = (Get-Location).Path
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Read-Json($p) { Get-Content -Raw -LiteralPath $p | ConvertFrom-Json -Depth 100 }
function ConvertTo-BashSingleQuoted([string]$Value) { return "'" + $Value.Replace("'", "'\\''") + "'" }
function Invoke-RebootValidation([string]$SaPassword,[int]$Port) {
  vagrant ssh -c 'sudo nohup /usr/sbin/shutdown -r now >/dev/null 2>&1 &'
  Start-Sleep -Seconds 15
  $ready = $false
  for ($i = 1; $i -le 60; $i++) {
    vagrant ssh -c 'echo reboot-ready'
    if ($LASTEXITCODE -eq 0) { $ready = $true; break }
    Start-Sleep -Seconds 5
  }
  if (-not $ready) { throw 'VM did not become reachable over SSH after reboot validation restart' }
  $quotedPassword = ConvertTo-BashSingleQuoted $SaPassword
  $validationCommand = "sudo systemctl is-enabled mssql-server >/dev/null && sudo systemctl is-active --quiet mssql-server && sudo ss -ltn | grep -q ':$Port ' && SQLCMDPASSWORD=$quotedPassword /opt/mssql-tools18/bin/sqlcmd -S localhost,$Port -U sa -C -l 30 -Q 'SET NOCOUNT ON; SELECT 1;' >/dev/null"
  vagrant ssh -c $validationCommand
  if ($LASTEXITCODE) { throw 'post-reboot foundation validation failed' }
}

$resolvedBuildDirectory = [System.IO.Path]::GetFullPath($BuildDirectory)
$log = Join-Path $resolvedBuildDirectory 'build.log'
Push-Location $resolvedBuildDirectory
try {
  & vagrant provision *>&1 | Tee-Object -FilePath $log -Append
  if ($LASTEXITCODE) { throw "vagrant provision failed with exit code $LASTEXITCODE" }
  $config = Read-Json (Join-Path $resolvedBuildDirectory 'config.json')
  $secrets = Read-Json (Join-Path $resolvedBuildDirectory 'secrets.json')
  Invoke-RebootValidation -SaPassword ([string]$secrets.database.sqlServer.saPassword) -Port ([int]$config.profile.database.sqlServer.port)
  & vagrant halt *>&1 | Tee-Object -FilePath $log -Append
  if ($LASTEXITCODE) { throw "vagrant halt failed with exit code $LASTEXITCODE" }
  $p = $config.profile
  $versionLabel = $p.windchillVersion.Substring(0,6)
  $boxName = "wc-$versionLabel-foundation-alma$($p.baseOperatingSystem.majorVersion)-sqlserver$($p.database.sqlServer.majorVersion)-virtualbox-$($p.artifactVersion).box"
  Remove-Item -Force -LiteralPath (Join-Path $resolvedBuildDirectory $boxName) -ErrorAction SilentlyContinue
  & vagrant package --output $boxName *>&1 | Tee-Object -FilePath $log -Append
  if ($LASTEXITCODE) { throw "vagrant package failed with exit code $LASTEXITCODE" }
  $publishRoot = Join-Path $p.paths.mockRepositoryDirectory "Foundations\wc-$versionLabel\$($p.artifactVersion)\virtualbox\sqlserver"
  New-Item -ItemType Directory -Force -Path $publishRoot | Out-Null
  $required = @($boxName,'foundation-manifest.json','validation-report.json','validation-report.txt','build.log')
  foreach ($file in $required) {
    $source = Join-Path $resolvedBuildDirectory $file
    if (-not (Test-Path -LiteralPath $source -PathType Leaf)) { throw "Required publication file was not found: $source" }
    Copy-Item -Force -LiteralPath $source -Destination $publishRoot
  }
  $publishedBox = Join-Path $publishRoot $boxName
  (Get-FileHash -Algorithm SHA256 -LiteralPath $publishedBox).Hash.ToLowerInvariant() | Set-Content -Encoding ascii -LiteralPath "$publishedBox.sha256"
  Write-Host "Resumed build completed and published to $publishRoot"
} finally {
  Pop-Location
}
