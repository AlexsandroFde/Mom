@echo off
title Iniciar Sistema Completo
cd /d "%~dp0"
echo ========================================
echo    Sistema de Contagem de Palavras
echo ========================================
echo.
echo Iniciando ActiveMQ...
start "ActiveMQ" cmd /c IniciarActiveMQ.bat
timeout /t 10 /nobreak >nul
echo.
echo Iniciando Dashboard...
start "Dashboard" cmd /c Dashboard.bat
timeout /t 2 /nobreak >nul
echo.
echo Iniciando Contador...
start "Contador" cmd /c ContadorPalavras.bat
timeout /t 2 /nobreak >nul
echo.
echo Iniciando Cliente...
start "Cliente" cmd /c Cliente.bat
echo.
echo Sistema iniciado
pause
