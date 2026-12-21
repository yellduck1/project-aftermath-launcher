@echo off
cd /d "%~dp0"
"%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe" -NoLogo -NoProfile -Command "$ErrorActionPreference='Stop';$c=Get-Content -LiteralPath '.publisher.local.json' -Raw|ConvertFrom-Json;& ([string]$c.pwsh) -NoLogo -NoProfile -File (Join-Path (Get-Location) 'publisher/Publish-Update.ps1');exit $LASTEXITCODE"
if errorlevel 1 pause
