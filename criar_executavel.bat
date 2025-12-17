@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul 2>&1

echo ========================================
echo    Sistema de Contagem de Palavras
echo      Build Simplificado (.bat)
echo ========================================
echo.

REM Definir caminhos
set SRC_DIR=src
set LIB_DIR=lib
set BIN_DIR=bin
set DIST_DIR=dist
set ACTIVEMQ_DIR=apache-activemq-6.2.0
set ACTIVEMQ_JAR=%ACTIVEMQ_DIR%\activemq-all-6.2.0.jar

REM Verificar Java
echo [1/5] Verificando Java...
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERRO: Java nao encontrado!
    pause
    exit /b 1
)

REM Criar diretorios
echo [2/5] Preparando diretorios...
if not exist "%BIN_DIR%" mkdir "%BIN_DIR%"
if not exist "%DIST_DIR%" mkdir "%DIST_DIR%"
if exist "%BIN_DIR%\*.class" del /Q "%BIN_DIR%\*.class"

REM Compilar
echo [3/5] Compilando codigo fonte...
javac -encoding UTF-8 -cp ".;%ACTIVEMQ_JAR%" -d "%BIN_DIR%" ^
    "%SRC_DIR%\Cliente.java" ^
    "%SRC_DIR%\LeitorLinhasPares.java" ^
    "%SRC_DIR%\LeitorLinhasImpares.java" ^
    "%SRC_DIR%\ContadorPalavras.java" ^
    "%SRC_DIR%\Dashboard.java"

if %errorlevel% neq 0 (
    echo ERRO: Falha na compilacao!
    pause
    exit /b 1
)

REM Criar JAR
echo [4/5] Criando JAR executavel...
echo Manifest-Version: 1.0> %BIN_DIR%\MANIFEST.MF
echo Main-Class: Cliente>> %BIN_DIR%\MANIFEST.MF
echo Class-Path: lib/activemq-all-6.2.0.jar lib/log4j-api-2.20.0.jar lib/log4j-core-2.20.0.jar>> %BIN_DIR%\MANIFEST.MF
echo.>> %BIN_DIR%\MANIFEST.MF

cd %BIN_DIR%
jar cfm ..\%DIST_DIR%\ContadorPalavras.jar MANIFEST.MF *.class
cd ..

REM Copiar dependencias
echo [5/5] Copiando arquivos necessarios...
if not exist "%DIST_DIR%\lib" mkdir "%DIST_DIR%\lib"
copy "%ACTIVEMQ_JAR%" "%DIST_DIR%\lib\" >nul
if exist "%LIB_DIR%\*.jar" copy "%LIB_DIR%\*.jar" "%DIST_DIR%\lib\" >nul

REM Copiar diretorio data
if not exist "%DIST_DIR%\data" mkdir "%DIST_DIR%\data"
if exist "data\*.txt" copy "data\*.txt" "%DIST_DIR%\data\" >nul 2>&1
if exist "data\*.properties" copy "data\*.properties" "%DIST_DIR%\data\" >nul 2>&1

REM Copiar ActiveMQ
echo Copiando Apache ActiveMQ (pode demorar)...
if not exist "%DIST_DIR%\apache-activemq-6.2.0" (
    xcopy /E /I /Q "%ACTIVEMQ_DIR%" "%DIST_DIR%\apache-activemq-6.2.0" >nul
)

REM Criar launchers
echo Criando launchers...

echo @echo off> "%DIST_DIR%\Cliente.bat"
echo title Cliente - Contador de Palavras>> "%DIST_DIR%\Cliente.bat"
echo cd /d "%%~dp0">> "%DIST_DIR%\Cliente.bat"
echo start javaw -Dfile.encoding=UTF-8 -cp "ContadorPalavras.jar;lib/*" Cliente>> "%DIST_DIR%\Cliente.bat"

echo @echo off> "%DIST_DIR%\Dashboard.bat"
echo title Dashboard - Monitor>> "%DIST_DIR%\Dashboard.bat"
echo cd /d "%%~dp0">> "%DIST_DIR%\Dashboard.bat"
echo start javaw -Dfile.encoding=UTF-8 -cp "ContadorPalavras.jar;lib/*" Dashboard>> "%DIST_DIR%\Dashboard.bat"

echo @echo off> "%DIST_DIR%\ContadorPalavras.bat"
echo title Contador de Palavras>> "%DIST_DIR%\ContadorPalavras.bat"
echo cd /d "%%~dp0">> "%DIST_DIR%\ContadorPalavras.bat"
echo start java -Dfile.encoding=UTF-8 -cp "ContadorPalavras.jar;lib/*" ContadorPalavras %%*>> "%DIST_DIR%\ContadorPalavras.bat"

echo @echo off> "%DIST_DIR%\IniciarActiveMQ.bat"
echo title Apache ActiveMQ>> "%DIST_DIR%\IniciarActiveMQ.bat"
echo cd /d "%%~dp0\apache-activemq-6.2.0\bin">> "%DIST_DIR%\IniciarActiveMQ.bat"
echo call activemq.bat start>> "%DIST_DIR%\IniciarActiveMQ.bat"
echo pause>> "%DIST_DIR%\IniciarActiveMQ.bat"

echo @echo off> "%DIST_DIR%\IniciarTudo.bat"
echo title Iniciar Sistema Completo>> "%DIST_DIR%\IniciarTudo.bat"
echo cd /d "%%~dp0">> "%DIST_DIR%\IniciarTudo.bat"
echo echo ========================================>> "%DIST_DIR%\IniciarTudo.bat"
echo echo    Sistema de Contagem de Palavras>> "%DIST_DIR%\IniciarTudo.bat"
echo echo ========================================>> "%DIST_DIR%\IniciarTudo.bat"
echo echo.>> "%DIST_DIR%\IniciarTudo.bat"
echo echo Iniciando ActiveMQ...>> "%DIST_DIR%\IniciarTudo.bat"
echo start "ActiveMQ" cmd /c IniciarActiveMQ.bat>> "%DIST_DIR%\IniciarTudo.bat"
echo timeout /t 10 /nobreak ^>nul>> "%DIST_DIR%\IniciarTudo.bat"
echo echo.>> "%DIST_DIR%\IniciarTudo.bat"
echo echo Iniciando Dashboard...>> "%DIST_DIR%\IniciarTudo.bat"
echo start "Dashboard" cmd /c Dashboard.bat>> "%DIST_DIR%\IniciarTudo.bat"
echo timeout /t 2 /nobreak ^>nul>> "%DIST_DIR%\IniciarTudo.bat"
echo echo.>> "%DIST_DIR%\IniciarTudo.bat"
echo echo Iniciando Contador...>> "%DIST_DIR%\IniciarTudo.bat"
echo start "Contador" cmd /c ContadorPalavras.bat>> "%DIST_DIR%\IniciarTudo.bat"
echo timeout /t 2 /nobreak ^>nul>> "%DIST_DIR%\IniciarTudo.bat"
echo echo.>> "%DIST_DIR%\IniciarTudo.bat"
echo echo Iniciando Cliente...>> "%DIST_DIR%\IniciarTudo.bat"
echo start "Cliente" cmd /c Cliente.bat>> "%DIST_DIR%\IniciarTudo.bat"
echo echo.>> "%DIST_DIR%\IniciarTudo.bat"
echo echo Sistema iniciado!>> "%DIST_DIR%\IniciarTudo.bat"
echo pause>> "%DIST_DIR%\IniciarTudo.bat"

echo.
echo ========================================
echo   BUILD CONCLUIDO!
echo ========================================
echo.
echo Arquivos criados em: %DIST_DIR%\
echo.
echo COMO USAR:
echo   - IniciarTudo.bat     (Inicia todo o sistema)
echo   - Cliente.bat         (So o cliente)
echo   - Dashboard.bat       (So o dashboard)
echo   - ContadorPalavras.bat (So o contador)
echo.
pause
