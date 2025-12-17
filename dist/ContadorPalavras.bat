@echo off
title Contador de Palavras
cd /d "%~dp0"
start java -Dfile.encoding=UTF-8 -cp "ContadorPalavras.jar;lib/*" ContadorPalavras %*
