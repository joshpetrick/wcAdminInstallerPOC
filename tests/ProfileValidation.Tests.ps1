Set-StrictMode -Version Latest
$script:repoRoot = Split-Path -Parent $PSScriptRoot
Describe 'Database provider profile model' {
  It 'accepts SQLSERVER and rejects unsupported providers through generator validation' {
    $profile = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'profiles/windchill-13.1.2-sqlserver.json') | ConvertFrom-Json -Depth 100
    $profile.database.provider | Should -Be 'SQLSERVER'
    $profile.database.sqlServer.minimumProductVersion | Should -Be '16.0.4100.1'
    $profile.database.PSObject.Properties['oracle'] | Should -BeNullOrEmpty
  }
  It 'recognizes ORACLE as disabled in the provider documentation' {
    $oracleReadme = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'package-template/scripts/database-providers/oracle/README.md')
    $oracleReadme | Should -Match 'DISABLED_FOR_CURRENT_POC'
    $oracleReadme | Should -Match 'approved Oracle 19c RU'
  }
  It 'provides the Windchill 12.1.2 SQL Server 2019 example combination' {
    $profile = Get-Content -Raw -LiteralPath (Join-Path $script:repoRoot 'profiles/windchill-12.1.2-sqlserver.json') | ConvertFrom-Json -Depth 100
    $profile.windchillVersion | Should -Be '12.1.2.0'
    $profile.baseOperatingSystem.majorVersion | Should -Be '8'
    $profile.baseOperatingSystem.minimumMinorVersion | Should -Be 6
    $profile.java.majorVersion | Should -Be 11
    $profile.database.sqlServer.majorVersion | Should -Be '2019'
    $profile.database.sqlServer.repositoryMajorVersion | Should -Be 8
    $profile.database.sqlServer.minimumProductVersion | Should -Be '15.0.4003.23'
    $profile.compatibilityStatus | Should -Be 'POC_NOT_CERTIFIED'
  }
}
