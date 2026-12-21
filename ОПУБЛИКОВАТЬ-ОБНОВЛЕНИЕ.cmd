@echo off
cd /d "%~dp0"
pwsh.exe -NoLogo -NoProfile -File "%~dp0publisher\Publish-Update.ps1"
if errorlevel 1 pause
