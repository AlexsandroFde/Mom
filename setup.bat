@echo off
echo ========================================
echo    Sistema de Contagem de Palavras
echo         Setup Script
echo ========================================
echo.

REM Criar diretorios se nao existirem
echo Criando estrutura de diretorios...
if not exist src mkdir src
if not exist lib mkdir lib
if not exist bin mkdir bin
if not exist docs mkdir docs
if not exist data mkdir data

REM Verificar Java
echo.
echo Verificando Java...
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERRO: Java nao encontrado!
    echo Instale o Java JDK 8+ e adicione ao PATH.
    pause
    exit /b 1
)
echo Java: OK

REM Verificar ActiveMQ
echo.
echo Verificando ActiveMQ...
if not exist apache-activemq-6.2.0\activemq-all-6.2.0.jar (
    echo AVISO: ActiveMQ 6.2.0 nao encontrado!
    echo Extraia apache-activemq-6.2.0 na raiz do projeto
    pause
    exit /b 1
)
if not exist apache-activemq-6.2.0\bin\activemq.bat (
    echo AVISO: ActiveMQ bin nao encontrado!
    pause
    exit /b 1
)
echo ActiveMQ: OK

REM Baixar Log4j2 se necessario
echo.
echo Verificando Log4j2...
if not exist lib\log4j-api-2.20.0.jar (
    echo Baixando log4j-api-2.20.0.jar...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/apache/logging/log4j/log4j-api/2.20.0/log4j-api-2.20.0.jar' -OutFile 'lib\log4j-api-2.20.0.jar'"
)

if not exist lib\log4j-core-2.20.0.jar (
    echo Baixando log4j-core-2.20.0.jar...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/apache/logging/log4j/log4j-core/2.20.0/log4j-core-2.20.0.jar' -OutFile 'lib\log4j-core-2.20.0.jar'"
)
echo Log4j2: OK

REM Criar arquivo de teste se nao existir
if not exist data\arquivo_teste.txt (
    echo.
    echo Criando arquivo de teste...
    (
        echo Este e um arquivo de teste para o sistema de contagem de palavras usando computacao paralela.
        echo A computacao distribuida permite processar grandes volumes de dados de forma eficiente.
        echo Sistemas de processamento paralelo sao fundamentais na computacao moderna.
        echo O conceito de paralelismo e essencial para a escalabilidade de sistemas.
    ) > data\arquivo_teste.txt
)

echo.
echo ========================================
echo   Setup concluido com sucesso!
echo ========================================
echo.
echo Proximos passos:
echo   1. Execute: build.bat    (compilar)
echo   2. Execute: start.bat    (iniciar sistema)
echo.
pause
