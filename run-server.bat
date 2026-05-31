@echo off
REM Quick start JChat Server
echo Starting JChat Server on port 8080...
mvn javafx:run -Djavafx.run.args="server"
pause
