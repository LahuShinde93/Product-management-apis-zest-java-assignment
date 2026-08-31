@REM ----------------------------------------------------------------------------
@REM Maven Startup Batch script
@REM ----------------------------------------------------------------------------

@IF "%DEBUG%" == "" @ECHO OFF
@SETLOCAL EnableExtensions EnableDelayedExpansion

set "DIRNAME=%~dp0"
if "%DIRNAME%" == "" set DIRNAME=.

if exist "%DIRNAME%apache-maven-3.9.6\bin\mvn.cmd" (
    call "%DIRNAME%apache-maven-3.9.6\bin\mvn.cmd" %*
) else (
    mvn %*
)
