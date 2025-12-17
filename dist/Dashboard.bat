@echo off
title Dashboard - Monitor
cd /d "%~dp0"
start javaw -Dfile.encoding=UTF-8 -cp "ContadorPalavras.jar;lib/*" Dashboard
