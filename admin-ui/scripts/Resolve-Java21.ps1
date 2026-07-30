[CmdletBinding()]
param()

$ErrorActionPreference = 'SilentlyContinue'
$candidates = [System.Collections.Generic.List[string]]::new()

function Add-JavaCandidate([string] $Path) {
    if ([string]::IsNullOrWhiteSpace($Path)) { return }
    $expanded = [Environment]::ExpandEnvironmentVariables($Path)
    if (Test-Path -LiteralPath $expanded -PathType Leaf) {
        $candidates.Add((Resolve-Path -LiteralPath $expanded).Path)
    }
}

if ($env:JAVA_HOME) { Add-JavaCandidate (Join-Path $env:JAVA_HOME 'bin\java.exe') }
$pathJava = Get-Command java.exe -CommandType Application | Select-Object -First 1
if ($pathJava) { Add-JavaCandidate $pathJava.Source }

$searchRoots = @(
    (Join-Path $env:USERPROFILE '.jdks'),
    (Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium'),
    (Join-Path $env:ProgramFiles 'Eclipse Adoptium'),
    (Join-Path $env:ProgramFiles 'Java'),
    (Join-Path $env:ProgramFiles 'Microsoft'),
    (Join-Path $env:ProgramFiles 'Amazon Corretto')
) | Where-Object { $_ -and (Test-Path -LiteralPath $_ -PathType Container) }

foreach ($root in $searchRoots) {
    Get-ChildItem -LiteralPath $root -Directory |
        Sort-Object LastWriteTime -Descending |
        ForEach-Object { Add-JavaCandidate (Join-Path $_.FullName 'bin\java.exe') }
}

foreach ($candidate in ($candidates | Select-Object -Unique)) {
    $versionText = (& $candidate -version 2>&1 | Out-String)
    if ($LASTEXITCODE -eq 0 -and $versionText -match 'version\s+"(?:1\.)?(\d+)') {
        if ([int] $Matches[1] -ge 21) {
            Write-Output $candidate
            exit 0
        }
    }
}

Write-Error @'
Java 21 or later is required but was not found. Install a JDK in IntelliJ
(File > Project Structure > SDKs) or from Eclipse Adoptium. No JAVA_HOME
configuration is required when the JDK is in a standard installation location.
'@
exit 1
