@echo off
title KisanUnnati Nexus - Backend API (Port 8085)
cd /d "%~dp0backend"
echo ========================================================
echo   Starting KisanUnnati Nexus Backend on Port 8085...
echo   Mode: Embedded Disk DB (Persistent)
echo ========================================================
mvn spring-boot:run -Dspring-boot.run.profiles=demo -Dspring-boot.run.jvmArguments="-Xms128m -Xmx384m"
pause
