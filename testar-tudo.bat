@echo off
chcp 65001 >nul
rem Testes de ponta a ponta. Precisa do Windows 10 ou superior (curl.exe e PowerShell ja vem instalados).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0testar-tudo.ps1"
set CODIGO=%errorlevel%
pause
exit /b %CODIGO%
