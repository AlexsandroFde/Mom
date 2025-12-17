@echo off
setlocal enabledelayedexpansion

echo ========================================
echo    Sistema de Contagem de Palavras
echo       Inicializacao Automatica
echo ========================================
echo.

REM Definir caminhos
set BIN_DIR=bin
set LIB_DIR=lib
set DATA_DIR=data
set ACTIVEMQ_DIR=apache-activemq-6.2.0
set ACTIVEMQ_JAR=%ACTIVEMQ_DIR%\activemq-all-6.2.0.jar
set LOG4J_API=%LIB_DIR%\log4j-api-2.20.0.jar
set LOG4J_CORE=%LIB_DIR%\log4j-core-2.20.0.jar
set CLASSPATH=%BIN_DIR%;%ACTIVEMQ_JAR%;%LOG4J_API%;%LOG4J_CORE%

REM Verificar se esta compilado
if not exist "%BIN_DIR%\Dashboard.class" (
    echo ERRO: Projeto nao compilado!
    echo Execute: build.bat
    pause
    exit /b 1
)

REM Verificar e iniciar ActiveMQ se necessario
echo [1/5] Verificando ActiveMQ...
netstat -an | findstr ":61616" >nul 2>&1
if %errorlevel% neq 0 (
    echo ActiveMQ nao detectado. Iniciando automaticamente...
    
    if not exist "apache-activemq-6.2.0\bin\activemq.bat" (
        echo ERRO: ActiveMQ nao encontrado em apache-activemq-6.2.0\
        pause
        exit /b 1
    )
    
    echo Iniciando ActiveMQ...
    start "ActiveMQ Server" cmd /k "cd /d "%CD%\apache-activemq-6.2.0\bin" && activemq.bat start && echo ActiveMQ iniciado! && pause"
    
    echo Aguardando ActiveMQ inicializar...
    timeout /t 10 /nobreak >nul
    
    REM Verificar novamente
    netstat -an | findstr ":61616" >nul 2>&1
    if %errorlevel% neq 0 (
        echo AVISO: ActiveMQ pode ainda estar inicializando...
        echo Aguarde mais alguns segundos antes de usar o sistema.
    )
) else (
    echo ActiveMQ: Ja esta rodando
)

REM Criar diretorio de logs se nao existir
if not exist logs mkdir logs

echo.
echo ========================================
echo   Iniciando componentes do sistema
echo ========================================
echo.

REM Iniciar Dashboard
echo [2/5] Iniciando Dashboard...
start "MOM - Dashboard" cmd /k "cd /d "%CD%" && echo Dashboard iniciado. && java -cp "%CLASSPATH%" Dashboard"
timeout /t 2 /nobreak >nul

REM Iniciar Contador 1
echo [3/5] Iniciando Contador 1...
start "MOM - Contador 1" cmd /k "cd /d "%CD%" && echo Contador 1 iniciado. && java -cp "%CLASSPATH%" ContadorPalavras 1"
timeout /t 2 /nobreak >nul

REM Iniciar Contador 2
echo [4/5] Iniciando Contador 2...
start "MOM - Contador 2" cmd /k "cd /d "%CD%" && echo Contador 2 iniciado. && java -cp "%CLASSPATH%" ContadorPalavras 2"
timeout /t 2 /nobreak >nul

REM Iniciar Cliente
echo [5/5] Iniciando Cliente...
timeout /t 1 /nobreak >nul
start "MOM - Cliente" cmd /k "cd /d "%CD%" && echo Cliente iniciado. && java -cp "%CLASSPATH%" Cliente"

echo.
echo ========================================
echo   Sistema iniciado com sucesso!
echo ========================================
echo.
echo Janelas abertas:
echo   - Dashboard (interface de visualizacao)
echo   - Contador 1 (processador worker)
echo   - Contador 2 (processador worker)
echo   - Cliente (interface de controle)
echo.
echo Como usar:
echo   1. Aguarde todas as janelas carregarem
echo   2. Na janela do Cliente:
echo      - Digite palavras-chave (ex: computacao,paralela,sistema)
echo      - Selecione o arquivo: data\arquivo_teste.txt
echo      - Clique em "Iniciar Processamento"
echo   3. Observe o Dashboard atualizando em tempo real
echo.
echo Para adicionar mais contadores, execute:
echo   add_contador.bat 3
echo.
echo Para encerrar tudo, feche esta janela ou pressione Ctrl+C
echo.
pause
