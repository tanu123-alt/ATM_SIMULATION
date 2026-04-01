@echo off
setlocal
echo ------------------------------------------------------------------
echo          G-BANK ATM SIMULATION - STARTUP SCRIPT
echo ------------------------------------------------------------------
echo Checking for active server on port 8080...
powershell -Command "Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }"
timeout /t 2 /nobreak > nul

echo Starting G-Bank ATM Server...
echo Please wait about 30 seconds for the screen to load.
echo Once started, open your browser at: http://localhost:8080
echo ------------------------------------------------------------------
".\apache-maven-3.9.6\bin\mvn.cmd" spring-boot:run
pause
