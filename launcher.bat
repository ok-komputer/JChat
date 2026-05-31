@echo off
setlocal enabledelayedexpansion

set SCRIPT_DIR=%~dp0
set JAR=%SCRIPT_DIR%JChat-1.0-SNAPSHOT.jar

if not exist "%JAR%" (
    echo [JChat] ERROR: JAR not found at %JAR%
    echo [JChat] Run 'package.bat' or 'mvn package' first.
    pause
    exit /b 1
)

echo ====================================
echo   JChat Launcher
echo ====================================
echo.

if "%1"=="server" (
    echo Starting JChat Server on port 8080...
    java -jar "%JAR%" server
) else if "%1"=="client" (
    echo Starting JChat Client...
    start javaw -jar "%JAR%"
) else (
    echo Usage: launcher.bat server^|client
    echo.
    set /p choice="Enter mode (server/client): "
    if "!choice!"=="server" (
        java -jar "%JAR%" server
    ) else if "!choice!"=="client" (
        start javaw -jar "%JAR%"
    ) else (
        echo Invalid choice.
    )
)

pause
