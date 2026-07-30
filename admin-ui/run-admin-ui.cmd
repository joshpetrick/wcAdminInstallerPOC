@echo off
setlocal
pushd "%~dp0"
call "%~dp0mvnw.cmd" spring-boot:run
set "RESULT=%errorlevel%"
popd
exit /b %RESULT%
