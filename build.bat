@echo off
echo ====================================
echo   JChat Build and Run
echo ====================================
echo.
echo [1] Compile
echo [2] Run Server (port 8080)
echo [3] Run Client
echo [4] Clean Build
echo [5] Package JAR
echo [6] Exit
echo.
set /p choice="Choose (1-6): "

if "%choice%"=="1" (
    mvn compile
    pause
) else if "%choice%"=="2" (
    mvn javafx:run -Djavafx.run.args="server"
) else if "%choice%"=="3" (
    mvn javafx:run
) else if "%choice%"=="4" (
    mvn clean compile
    pause
) else if "%choice%"=="5" (
    mvn package
    echo.
    echo JAR file: target\JChat-1.0-SNAPSHOT.jar
    pause
) else if "%choice%"=="6" (
    exit
) else (
    echo Invalid choice.
    pause
)
