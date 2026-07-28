#!/usr/bin/env bash
set -euo pipefail
source /vagrant/scripts/common.sh
cfg='.profile.database.sqlServer'
validate_config(){
  local sql_version repository_major
  [[ "$(database_provider)" == SQLSERVER ]]
  sql_version="$(json "$cfg.majorVersion")"
  repository_major="$(json "$cfg.repositoryMajorVersion")"
  [[ "$sql_version" == 2019 || "$sql_version" == 2022 ]]
  [[ "$(json "$cfg.installationSource")" == MICROSOFT_PACKAGE_REPOSITORY ]]
  [[ "$repository_major" == 8 || "$repository_major" == 9 ]]
}
validate_repos(){
  local sql_version repository_major
  sql_version="$(json "$cfg.majorVersion")"
  repository_major="$(json "$cfg.repositoryMajorVersion")"
  for url in \
    "https://packages.microsoft.com/config/rhel/$repository_major/mssql-server-$sql_version.repo" \
    "https://packages.microsoft.com/config/rhel/$repository_major/prod.repo"; do
    curl --fail --silent --show-error --location --head --connect-timeout 20 "$url" >/dev/null || {
      echo "Cannot reach Microsoft package endpoint $url. Check DNS, HTTPS inspection/proxy settings, certificates, and repository availability."
      return 1
    }
  done
}
install_sqlserver_package(){
  local policy pinned package_spec
  policy="$(json "$cfg.packageVersionPolicy")"
  pinned="$(json "$cfg.pinnedPackageVersion")"
  if [[ "$policy" == "PINNED" ]]; then
    [[ -n "$pinned" ]] || { echo "SQL Server packageVersionPolicy is PINNED but pinnedPackageVersion is empty."; return 1; }
    package_spec="mssql-server-$pinned"
  else
    package_spec="mssql-server"
  fi
  dnf -y install "$package_spec"
}
install_sql_tools(){
  # AlmaLinux 9 AppStream can install a newer unixODBC than Microsoft's RHEL 9 tools repo expects.
  # Allow DNF to replace the AppStream unixODBC packages with the Microsoft-compatible set instead of failing.
  ACCEPT_EULA=Y dnf -y install --allowerasing mssql-tools18 unixODBC-devel
}
main(){
  local sql_version repository_major repository_root
  validate_config
  validate_repos
  sql_version="$(json "$cfg.majorVersion")"
  repository_major="$(json "$cfg.repositoryMajorVersion")"
  repository_root="https://packages.microsoft.com/config/rhel/$repository_major"
  curl --fail --silent --show-error --location "$repository_root/mssql-server-$sql_version.repo" -o "/etc/yum.repos.d/mssql-server-$sql_version.repo"
  curl --fail --silent --show-error --location "$repository_root/prod.repo" -o /etc/yum.repos.d/msprod.repo
  install_sqlserver_package
  install_sql_tools
  local sqlcmd
  sqlcmd="$(sqlcmd_path)"
  "$sqlcmd" -? >/dev/null
  rpm -q mssql-server > "$VALIDATION/mssql-server-package-version.txt"
  rpm -q unixODBC unixODBC-devel mssql-tools18 > "$VALIDATION/mssql-tools-package-versions.txt"
}
main "$@"
