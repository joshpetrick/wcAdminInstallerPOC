@REM Maven Wrapper startup script for Windows.
@REM Maven itself is downloaded by the wrapper; only Java 21 is required.
@echo off
setlocal

set "MAVEN_PROJECTBASEDIR=%~dp0"
set "WRAPPER_DIR=%MAVEN_PROJECTBASEDIR%.mvn\wrapper"
set "WRAPPER_JAR=%WRAPPER_DIR%\maven-wrapper.jar"
set "WRAPPER_URL=https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar"

set "JAVA_EXE="
for /f "usebackq delims=" %%J in (`powershell.exe -NoLogo -NoProfile -NonInteractive -ExecutionPolicy Bypass -File "%MAVEN_PROJECTBASEDIR%scripts\Resolve-Java21.ps1"`) do set "JAVA_EXE=%%J"
if not defined JAVA_EXE (
  echo ERROR: Java 21 or later was not found in PATH, JAVA_HOME, IntelliJ .jdks, or standard install locations. 1>&2
  echo Install a Java 21 JDK, then run run-admin-ui.cmd again. No environment variables are required. 1>&2
  exit /b 1
)

if not exist "%WRAPPER_JAR%" (
  if not exist "%WRAPPER_DIR%" mkdir "%WRAPPER_DIR%"
  echo Downloading Maven Wrapper...
  powershell.exe -NoLogo -NoProfile -NonInteractive -ExecutionPolicy Bypass -Command ^
    "$ErrorActionPreference = 'Stop'; [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -UseBasicParsing -Uri '%WRAPPER_URL%' -OutFile '%WRAPPER_JAR%'"
  if errorlevel 1 (
    echo ERROR: Could not download Maven Wrapper from %WRAPPER_URL%. 1>&2
    echo Check proxy/firewall settings and delete any partial file at "%WRAPPER_JAR%" before retrying. 1>&2
    if exist "%WRAPPER_JAR%" del /q "%WRAPPER_JAR%"
    exit /b 1
  )
)

"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" "-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %errorlevel%
