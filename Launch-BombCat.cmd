@echo off
setlocal
title BombCat
cd /d "%~dp0"

set "BOMBCAT_JAR=%~dp0target\bombcat-ai-v2-1.0-SNAPSHOT.jar"
if not exist "%BOMBCAT_JAR%" (
    echo The cats are not built yet. Run: mvn package
    pause
    exit /b 1
)

if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    set "BOMBCAT_JAVA=%JAVA_HOME%\bin\java.exe"
    goto launch
)
where java.exe >nul 2>&1
if errorlevel 1 (
    echo Java was not found. Install JDK 17 or newer and set JAVA_HOME or PATH.
    pause
    exit /b 1
)
set "BOMBCAT_JAVA=java.exe"

:launch
"%BOMBCAT_JAVA%" -jar "%BOMBCAT_JAR%"
if errorlevel 1 (
    echo.
    echo The cats could not start. See the error above.
    pause
    exit /b 1
)
exit /b 0
