@echo off
cd /d "%~dp0.."
powershell.exe -NoProfile -ExecutionPolicy Bypass -NoExit -File "%~dp0build-release-v2.2.1.ps1"
