# Profiles and new Windchill versions

The active profile is `profiles/windchill-13.1.2-sqlserver.json`. It targets Windchill `13.1.2.0`, AlmaLinux 9.6 or later, Java 21, and the `SQLSERVER` database provider.

## Windchill 12.1.2 SQL Server example

`profiles/windchill-12.1.2-sqlserver.json` is a second, explicitly non-certified POC example. It selects the generation-era foundation combination for Windchill `12.1.2.0`: Amazon Corretto Java 11, SQL Server 2019 Developer on Linux, and AlmaLinux 8.6 or later as a RHEL-compatible guest. The SQL Server provider resolves packages from Microsoft's RHEL 8 SQL Server 2019 repository and requires product version `15.0.4003.23` or later.

AlmaLinux is used only for technical POC validation; this example does not claim that PTC or Microsoft certifies AlmaLinux for the exact stack. Confirm the versions against the PTC Software Matrices and your organization's approved platform policy before using the profile beyond the POC.

Generate this package from the repository root:

```powershell
pwsh .\Generate-Package.ps1 -ProfilePath .\profiles\windchill-12.1.2-sqlserver.json -OutputDirectory .\output -Force
```

Database configuration is provider-neutral at the top level:

```json
"database": {
  "provider": "SQLSERVER",
  "profileId": "sqlserver-2022-developer-linux",
  "sqlServer": { }
}
```

Use `packageVersionPolicy: LATEST_AVAILABLE` for the POC so Microsoft repositories provide a current cumulative update for the selected SQL Server release. A future approved profile can set `packageVersionPolicy: PINNED` and provide `pinnedPackageVersion` for reproducibility. SQL Server 2022 on RHEL 9 must remain at `16.0.4100.1` or later; the SQL Server 2019/RHEL 8 example requires `15.0.4003.23` or later.

Oracle may be reintroduced through `database.provider: ORACLE` only after a future profile supplies approved Oracle media, OPatch, and RU inputs. The current generator recognizes Oracle but rejects it as `DISABLED_FOR_CURRENT_POC`.
