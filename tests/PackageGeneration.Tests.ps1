Set-StrictMode -Version Latest
$script:repoRoot = Split-Path -Parent $PSScriptRoot
$script:generator = Join-Path $script:repoRoot 'Generate-Package.ps1'

Describe 'SQL Server provider package generation' {
  It 'renders a SQL Server package without Oracle response templates or media checks' {
    $out = Join-Path ([System.IO.Path]::GetTempPath()) ("wc-package-test-" + [guid]::NewGuid())
    try {
      & $script:generator -ProfilePath (Join-Path $script:repoRoot 'profiles/windchill-13.1.2-sqlserver.json') -OutputDirectory $out -Force
      $pkg = Get-ChildItem -LiteralPath $out -Directory | Select-Object -First 1
      $pkg.Name | Should -Match 'sqlserver'
      Test-Path (Join-Path $pkg.FullName 'scripts/database-providers/sqlserver/install.sh') | Should -BeTrue
      Test-Path (Join-Path $pkg.FullName 'scripts/database-providers/oracle/response-templates') | Should -BeFalse
      (Get-Content -Raw (Join-Path $pkg.FullName 'Vagrantfile')) | Should -Not -Match 'Oracle installer was not found'
      (Get-Content -Raw (Join-Path $pkg.FullName 'config.json')) | Should -Match '"provider":\s*"SQLSERVER"'
      (Get-Content -Raw (Join-Path $pkg.FullName 'Vagrantfile')) | Should -Not -Match "inline: 'reboot'"
    } finally { Remove-Item -Recurse -Force -LiteralPath $out -ErrorAction SilentlyContinue }
  }

  It 'contains provider dispatch and SQL Server installation requirements' {
    $common = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/scripts/common.sh')
    $install = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/scripts/database-providers/sqlserver/install.sh')
    $configure = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/scripts/database-providers/sqlserver/configure.sh')
    $validate = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/scripts/database-providers/sqlserver/validate.sh')
    $start = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/Start-Foundation-Build.ps1')
    $resume = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/Resume-Foundation-Build.ps1')
    $common | Should -Match 'dispatch_provider'
    $install | Should -Match 'mssql-server-\$sql_version\.repo'
    $install | Should -Match 'mssql-tools18'
    $install | Should -Match '--allowerasing'
    $install | Should -Match 'ACCEPT_EULA=Y'
    $install | Should -Not -Match 'xargs'
    $configure | Should -Match 'MSSQL_SA_PASSWORD'
    $configure | Should -Match 'wait_for_sqlserver'
    $configure | Should -Match 'timeout 900'
    $configure | Should -Match 'SQLCMDPASSWORD'
    $configure | Should -Match 'ensure_mssql_conf_key'
    $configure | Should -Match "sp_configure 'Agent XPs'"
    $configure | Should -Not -Match '(^|[^A-Z_])SA_PASSWORD='
    $validate | Should -Match "SERVERPROPERTY\('ProductVersion'\)"
    $validate | Should -Match 'FoundationValidation'
    $validate | Should -Match 'read_mssql_conf_bool'
    $validate | Should -Match '/var/opt/mssql/mssql.conf'
    $validate | Should -Match 'SQL Server Agent expected true'
    $validate | Should -Match 'Agent XPs'
    $validate | Should -Match 'No setting for the given option'
    $start | Should -Match 'Invoke-RebootValidation'
    $start | Should -Match 'sudo nohup /usr/sbin/shutdown -r now'
    $start | Should -Match 'SQLCMDPASSWORD'
    $start | Should -Not -Match 'vagrant reload --force'
    $resume | Should -Match 'vagrant provision'
    $resume | Should -Match 'vagrant package --output'
    $resume | Should -Match 'mockRepositoryDirectory'
    $resume | Should -Match 'Resumed build completed and published'
  }

  It 'renders the Windchill 12.1.2 profile with version-aware provider settings' {
    $out = Join-Path ([System.IO.Path]::GetTempPath()) ("wc-package-test-" + [guid]::NewGuid())
    try {
      & $script:generator -ProfilePath (Join-Path $script:repoRoot 'profiles/windchill-12.1.2-sqlserver.json') -OutputDirectory $out -Force
      $pkg = Get-ChildItem -LiteralPath $out -Directory | Select-Object -First 1
      $config = Get-Content -Raw (Join-Path $pkg.FullName 'config.json') | ConvertFrom-Json -Depth 100
      $config.profile.java.majorVersion | Should -Be 11
      $config.profile.baseOperatingSystem.majorVersion | Should -Be '8'
      $config.profile.database.sqlServer.majorVersion | Should -Be '2019'
      (Get-Content -Raw (Join-Path $pkg.FullName 'scripts/database-providers/sqlserver/install.sh')) | Should -Match 'repository_major'
    } finally { Remove-Item -Recurse -Force -LiteralPath $out -ErrorAction SilentlyContinue }
  }

  It 'active SQL Server scripts contain no Oracle installer commands' {
    $active = @('01-prepare-linux.sh','02-install-java.sh','03-install-database.sh','04-configure-database.sh','05-validate-database.sh','06-reboot-validation.sh','07-sanitize-foundation.sh','08-validate-foundation.sh') |
      ForEach-Object { Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot "package-template/scripts/$_") }
    ($active -join "`n") | Should -Not -Match 'dbca|netca|lsnrctl|sqlplus|LINUX\.X64_193000_db_home\.zip|OPatch|ORACLE_HOME|ORACLE_BASE'
  }
}


Describe 'Documentation entry points' {
  It 'main README links chapter docs and cleanup command' {
    $readme = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'README.md')
    $readme | Should -Match 'docs/01-concepts-and-architecture.md'
    $readme | Should -Match 'docs/02-admin-build-procedure.md'
    $readme | Should -Match 'docs/03-box-usage-and-ssh.md'
    $readme | Should -Match 'docs/07-artifacts-and-success-validation.md'
    $readme | Should -Match 'docs/08-command-reference.md'
    $readme | Should -Match 'docs/09-glossary.md'
    $readme | Should -Match 'Clean-Foundation-Build.ps1'
    $readme | Should -Match 'Prerequisites summary'
    $readme | Should -Match 'VBoxManage'
  }

  It 'generated package README preserves cleanup and resume instructions' {
    $packageReadme = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/README.md.template')
    $packageReadme | Should -Match 'Start-Foundation-Build.ps1'
    $packageReadme | Should -Match 'Resume-Foundation-Build.ps1'
    $packageReadme | Should -Match 'Clean-Foundation-Build.ps1'
    $packageReadme | Should -Match 'Prerequisites on the Windows build host'
    $packageReadme | Should -Match '12 characters'
  }
}
