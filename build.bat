@echo off
setlocal enabledelayedexpansion

echo ========================================
echo    Sistema de Contagem de Palavras
echo         Build Script
echo ========================================
echo.

REM Definir caminhos
set SRC_DIR=src
set LIB_DIR=lib
set BIN_DIR=bin
set ACTIVEMQ_DIR=apache-activemq-6.2.0
set ACTIVEMQ_JAR=%ACTIVEMQ_DIR%\activemq-all-6.2.0.jar
set LOG4J_API=%LIB_DIR%\log4j-api-2.20.0.jar
set LOG4J_CORE=%LIB_DIR%\log4j-core-2.20.0.jar

REM Verificar dependencias
echo [1/3] Verificando dependencias...
if not exist "%ACTIVEMQ_JAR%" (
    echo ERRO: %ACTIVEMQ_JAR% nao encontrado!
    echo Execute setup.bat primeiro.
    pause
    exit /b 1
)

if not exist "%LOG4J_API%" (
    echo AVISO: Log4j nao encontrado. Baixando...
    call setup.bat
)

REM Limpar diretorio bin
echo [2/3] Limpando arquivos antigos...
if exist "%BIN_DIR%\*.class" del /Q "%BIN_DIR%\*.class"

REM Compilar
echo [3/3] Compilando codigo fonte...
javac -encoding UTF-8 -cp ".;%ACTIVEMQ_JAR%" -d "%BIN_DIR%" ^
    "%SRC_DIR%\Cliente.java" ^
    "%SRC_DIR%\LeitorLinhasPares.java" ^
    "%SRC_DIR%\LeitorLinhasImpares.java" ^
    "%SRC_DIR%\ContadorPalavras.java" ^
    "%SRC_DIR%\Dashboard.java"

if %errorlevel% neq 0 (
    echo.
    echo ERRO: Falha na compilacao!
    pause
    exit /b 1
)

echo.
echo ========================================
echo   Compilacao concluida com sucesso!
echo ========================================
echo.
echo Para executar o sistema use: start.bat
echo.
pause
