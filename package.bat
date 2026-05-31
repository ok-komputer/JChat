@echo off
echo Building JChat...
mvn clean package
if %errorlevel% neq 0 (
    echo Build FAILED!
    pause
    exit /b 1
)
echo.
echo ====================================
echo   Build SUCCESS
echo ====================================
echo.
echo JAR: target\JChat-1.0-SNAPSHOT.jar
echo.
echo Run server: java -jar target\JChat-1.0-SNAPSHOT.jar server
echo Run client: java -jar target\JChat-1.0-SNAPSHOT.jar
echo.
pause
