@echo off
setlocal
pushd "%~dp0"

echo Running all Windchill Foundation Manager tests...
call "%~dp0mvnw.cmd" test
set "RESULT=%errorlevel%"

if "%RESULT%"=="0" (
  echo.
  echo All tests passed. Reports: %~dp0target\surefire-reports
) else (
  echo.
  echo One or more tests failed. Review: %~dp0target\surefire-reports 1>&2
)

popd
exit /b %RESULT%
