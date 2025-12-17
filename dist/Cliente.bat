@echo off
title Cliente - Contador de Palavras
cd /d "%~dp0"
start javaw -Dfile.encoding=UTF-8 -cp "ContadorPalavras.jar;lib/*" Cliente
