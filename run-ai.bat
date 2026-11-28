@echo off
title KisanUnnati Nexus - AI Microservice (Port 8000)
cd /d "%~dp0ai-service"
echo ========================================================
echo   Starting KisanUnnati Nexus AI Service on Port 8000...
echo ========================================================
python -m uvicorn main:app --host 0.0.0.0 --port 8000 --reload
pause
