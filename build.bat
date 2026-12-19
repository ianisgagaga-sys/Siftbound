@echo off
setlocal
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle is not installed or is not on PATH.
  echo Install Gradle 8.14 or newer, then run this file again.
  pause
  exit /b 1
)
gradle :paper:build :fabric:build
if errorlevel 1 exit /b 1
echo.
echo Build complete. Check paper\build\libs and fabric\build\libs.
pause
