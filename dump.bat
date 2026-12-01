@echo off
cd /d "%~dp0"
REM Crystal Optimizer - dump skripti. Netice: crystalpvp_dump.zip
REM Tez variant (source-suz, yalniz metod imzalari):  dump.bat -SkipSources
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\dump.ps1" %*
if errorlevel 1 echo.& echo ===== DUMP UGURSUZ OLDU =====
pause
